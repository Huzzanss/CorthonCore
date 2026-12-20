package com.corthon.core.discord;

import com.corthon.core.CorthonCore;
import org.bukkit.configuration.file.FileConfiguration;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Sends messages to Discord webhooks. Messages go through one background queue, so they keep
 * their order and stay under Discord's rate limit. Mentions are always disabled.
 */
public final class DiscordNotifier {

    /** A Discord channel, each with its own webhook in config.yml. */
    public enum Channel {
        SERVER_STATUS("server-status"),
        PLAYER_ACTIVITY("player-activity"),
        ACHIEVEMENTS("achievements"),
        ANNOUNCEMENTS("announcements");

        private final String key;

        Channel(String key) {
            this.key = key;
        }

        public String key() {
            return key;
        }

        public static Optional<Channel> fromKey(String key) {
            for (Channel channel : values()) {
                if (channel.key.equalsIgnoreCase(key)) {
                    return Optional.of(channel);
                }
            }
            return Optional.empty();
        }
    }

    public static final String SERVER_START = "server-start";
    public static final String SERVER_STOP = "server-stop";
    public static final String JOIN = "join";
    public static final String QUIT = "quit";
    public static final String DEATH = "death";
    public static final String ADVANCEMENT = "advancement";

    private static final List<String> EVENTS = List.of(SERVER_START, SERVER_STOP, JOIN, QUIT, DEATH, ADVANCEMENT);
    private static final Pattern ID_PATTERN = Pattern.compile("\"id\"\\s*:\\s*\"(\\d+)\"");
    private static final int MAX_LENGTH = 2000;
    private static final int MAX_ATTEMPTS = 3;

    private final CorthonCore plugin;
    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();
    private final ExecutorService executor = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "CorthonCore-Discord");
        thread.setDaemon(true);
        return thread;
    });
    private final AtomicInteger pending = new AtomicInteger();

    private final Map<Channel, String> webhooks = new EnumMap<>(Channel.class);
    private final Set<String> enabledEvents = new HashSet<>();
    private boolean enabled;
    private String username = "CorthonCore";

    public DiscordNotifier(CorthonCore plugin) {
        this.plugin = plugin;
    }

    /** Reads the discord section of config.yml. Call on start and on reload. */
    public void reload() {
        FileConfiguration config = plugin.getConfig();
        enabled = config.getBoolean("discord.enabled", false);
        username = config.getString("discord.username", "CorthonCore");

        webhooks.clear();
        for (Channel channel : Channel.values()) {
            String url = config.getString("discord.webhooks." + channel.key(), "").trim();
            if (!url.isEmpty()) {
                webhooks.put(channel, url);
            }
        }

        enabledEvents.clear();
        for (String event : EVENTS) {
            if (config.getBoolean("discord.events." + event, true)) {
                enabledEvents.add(event);
            }
        }
    }

    public boolean isEnabled() {
        return enabled;
    }

    /** @return true if Discord is on and the channel has a webhook URL. */
    public boolean isReady(Channel channel) {
        return enabled && webhooks.containsKey(channel);
    }

    /** @return how many messages are waiting in the queue or being sent. */
    public int pendingCount() {
        return pending.get();
    }

    /** Sends a message for an event, but only when that event is turned on in config. */
    public void event(String event, Channel channel, String content) {
        if (enabledEvents.contains(event)) {
            send(channel, content);
        }
    }

    /** Queues a message for a channel. Does nothing if the channel is not ready. */
    public void send(Channel channel, String content) {
        if (!isReady(channel)) {
            return;
        }
        String url = webhooks.get(channel);
        String body = payload(content);
        pending.incrementAndGet();
        executor.submit(() -> {
            try {
                deliver(url, body);
            } finally {
                pending.decrementAndGet();
            }
        });
    }

    /** Sends a test message and reports success. Callers must check isReady() first. */
    public CompletableFuture<Boolean> test(Channel channel, String content) {
        String url = webhooks.get(channel);
        String body = payload(content);
        return CompletableFuture.supplyAsync(() -> deliver(url, body), executor);
    }

    /**
     * Creates the status message, or edits it if existingId is set. If the message was deleted,
     * a new one is created. onNewId receives the ID of every message that is created.
     * Callers must check isReady(SERVER_STATUS) first.
     */
    public CompletableFuture<Void> updateStatus(String content, String existingId, Consumer<String> onNewId) {
        String url = webhooks.get(Channel.SERVER_STATUS);
        return CompletableFuture.runAsync(() -> upsertStatusMessage(url, content, existingId, onNewId), executor);
    }

    /** Sends everything still in the queue, then stops. Called on plugin disable. */
    public void shutdown() {
        executor.shutdown();
        try {
            if (!executor.awaitTermination(5, TimeUnit.SECONDS)) {
                plugin.getLogger().warning("Some Discord messages could not be sent before shutdown.");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private String payload(String content) {
        return "{\"username\":" + jsonString(username)
                + "," + contentFields(content) + "}";
    }

    private static String contentFields(String content) {
        return "\"content\":" + jsonString(truncate(content))
                + ",\"allowed_mentions\":{\"parse\":[]}";
    }

    private boolean deliver(String url, String body) {
        HttpRequest request;
        try {
            request = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();
        } catch (IllegalArgumentException e) {
            plugin.getLogger().warning("Discord webhook URL is invalid.");
            return false;
        }

        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                HttpResponse<Void> response = client.send(request, HttpResponse.BodyHandlers.discarding());
                int status = response.statusCode();
                if (status >= 200 && status < 300) {
                    return true;
                }
                if (status == 429 && attempt < MAX_ATTEMPTS) {
                    Thread.sleep(retryAfterMillis(response));
                    continue;
                }
                // The URL is never logged, because it is a secret
                plugin.getLogger().warning("Discord webhook responded with HTTP " + status);
                return false;
            } catch (IOException e) {
                plugin.getLogger().warning("Discord webhook request failed: " + e.getClass().getSimpleName());
                return false;
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return false;
            }
        }
        return false;
    }

    private void upsertStatusMessage(String url, String content, String existingId, Consumer<String> onNewId) {
        try {
            if (existingId != null) {
                Response edit = call("PATCH", url + "/messages/" + existingId, "{" + contentFields(content) + "}");
                if (edit.status() >= 200 && edit.status() < 300) {
                    return;
                }
                if (edit.status() != 404) {
                    plugin.getLogger().warning("Discord status update responded with HTTP " + edit.status());
                    return;
                }
                // 404 means the message was deleted, so a new one is created below
            }

            String separator = url.contains("?") ? "&" : "?";
            Response created = call("POST", url + separator + "wait=true", payload(content));
            if (created.status() < 200 || created.status() >= 300) {
                plugin.getLogger().warning("Discord status post responded with HTTP " + created.status());
                return;
            }
            Matcher matcher = ID_PATTERN.matcher(created.body());
            if (matcher.find()) {
                onNewId.accept(matcher.group(1));
            }
        } catch (IOException e) {
            plugin.getLogger().warning("Discord status request failed: " + e.getClass().getSimpleName());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private record Response(int status, String body) {
    }

    private Response call(String method, String url, String body) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/json")
                .method(method, HttpRequest.BodyPublishers.ofString(body))
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        return new Response(response.statusCode(), response.body());
    }

    private static long retryAfterMillis(HttpResponse<?> response) {
        return response.headers().firstValue("retry-after")
                .map(value -> {
                    try {
                        return (long) (Double.parseDouble(value) * 1000);
                    } catch (NumberFormatException e) {
                        return 1000L;
                    }
                })
                .orElse(1000L) + 100L;
    }

    /** Escapes text that a player or admin typed, so Discord markdown does not break. */
    public static String markdown(String text) {
        StringBuilder out = new StringBuilder(text.length());
        for (char c : text.toCharArray()) {
            if ("\\*_~`|>[]()#".indexOf(c) >= 0) {
                out.append('\\');
            }
            out.append(c);
        }
        return out.toString();
    }

    private static String truncate(String text) {
        return text.length() <= MAX_LENGTH ? text : text.substring(0, MAX_LENGTH - 3) + "...";
    }

    private static String jsonString(String value) {
        StringBuilder out = new StringBuilder("\"");
        for (char c : value.toCharArray()) {
            switch (c) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                default -> {
                    if (c < 0x20) {
                        out.append(String.format("\\u%04x", (int) c));
                    } else {
                        out.append(c);
                    }
                }
            }
        }
        return out.append('"').toString();
    }
}
