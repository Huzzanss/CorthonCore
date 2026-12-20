package com.corthon.core.managers;

import com.corthon.core.CorthonCore;
import com.corthon.core.database.SettingsDao;
import com.corthon.core.discord.DiscordNotifier;
import com.corthon.core.lang.Lang;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.scheduler.BukkitTask;

import java.sql.SQLException;

/**
 * Keeps one live status message in the server-status Discord channel. The message is edited every
 * 5 minutes with the number of online players in each world. Its ID is saved in the settings table.
 */
public final class DiscordStatusManager {

    static final String MESSAGE_ID_KEY = "discord.status.message-id";
    private static final long PERIOD_TICKS = 5L * 60L * 20L;
    private static final long FIRST_DELAY_TICKS = 30L * 20L;

    private final CorthonCore plugin;
    private final SettingsDao settings;
    private BukkitTask task;

    public DiscordStatusManager(CorthonCore plugin, SettingsDao settings) {
        this.plugin = plugin;
        this.settings = settings;
    }

    public void start() {
        stop();
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::update, FIRST_DELAY_TICKS, PERIOD_TICKS);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
    }

    /** Updates the status message now. Does nothing if the status channel is not set up. */
    public void update() {
        DiscordNotifier discord = plugin.getDiscordNotifier();
        if (!discord.isReady(DiscordNotifier.Channel.SERVER_STATUS)) {
            return;
        }

        String existingId;
        try {
            existingId = settings.get(MESSAGE_ID_KEY).orElse(null);
        } catch (SQLException e) {
            plugin.getLogger().warning("Failed to read the status message ID: " + e.getMessage());
            existingId = null;
        }

        discord.updateStatus(buildContent(), existingId, this::saveMessageId)
                .exceptionally(error -> {
                    plugin.getLogger().warning("Discord status update failed: " + error.getMessage());
                    return null;
                });
    }

    private void saveMessageId(String id) {
        try {
            settings.put(MESSAGE_ID_KEY, id);
        } catch (SQLException e) {
            plugin.getLogger().warning("Failed to save the status message ID: " + e.getMessage());
        }
    }

    private String buildContent() {
        StringBuilder content = new StringBuilder(Lang.get("status.discord-header")).append('\n');
        int total = 0;
        for (World world : Bukkit.getWorlds()) {
            int count = world.getPlayers().size();
            total += count;
            content.append(Lang.get("status.discord-world",
                    "world", DiscordNotifier.markdown(world.getName()),
                    "count", count)).append('\n');
        }
        content.append(Lang.get("status.discord-total", "total", total)).append('\n');
        content.append(Lang.get("status.discord-updated",
                "time", "<t:" + (System.currentTimeMillis() / 1000L) + ":R>"));
        return content.toString();
    }
}
