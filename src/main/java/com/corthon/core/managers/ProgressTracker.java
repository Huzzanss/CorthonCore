package com.corthon.core.managers;

import com.corthon.core.CorthonCore;
import com.corthon.core.database.ProgressDao;
import org.bukkit.Bukkit;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;

/**
 * Tracks per-player numeric stats (playtime, deaths, and so on).
 * Values change on the main thread and stay in memory. Writes go to a single background thread,
 * so they reach the database in the same order they were made.
 *
 * A stat is only written after the player's stats have finished loading. Changes made
 * before loading finishes are merged into the stored total when loading completes.
 */
public final class ProgressTracker {

    /** Seconds played. Increased by 60 every minute while the player is online. */
    public static final String PLAYTIME = "playtime";
    /** Number of deaths. */
    public static final String DEATHS = "deaths";

    private static final class PlayerStats {
        boolean loaded;
        boolean unloadWhenLoaded;
        Runnable onLoaded;
        final Map<String, Long> values = new HashMap<>();
        final Set<String> dirty = new HashSet<>();
    }

    private final CorthonCore plugin;
    private final ProgressDao dao;
    private final Map<UUID, PlayerStats> players = new HashMap<>();
    private final ExecutorService writer = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "CorthonCore-Progress");
        thread.setDaemon(true);
        return thread;
    });

    public ProgressTracker(CorthonCore plugin, ProgressDao dao) {
        this.plugin = plugin;
        this.dao = dao;
    }

    /** Adds to a stat. Main thread only. */
    public void add(UUID id, String stat, long amount) {
        PlayerStats stats = players.computeIfAbsent(id, key -> new PlayerStats());
        stats.values.merge(stat, amount, Long::sum);
        stats.dirty.add(stat);
    }

    /** Sets a stat to an exact value. Main thread only. */
    public void set(UUID id, String stat, long value) {
        PlayerStats stats = players.computeIfAbsent(id, key -> new PlayerStats());
        stats.values.put(stat, value);
        stats.dirty.add(stat);
    }

    /** @return the current value, or 0 if the player's stats are not loaded yet. */
    public long get(UUID id, String stat) {
        PlayerStats stats = players.get(id);
        return stats == null ? 0L : stats.values.getOrDefault(stat, 0L);
    }

    /** Loads a player's stats in the background. Called on join. */
    public void load(UUID id) {
        load(id, null);
    }

    /** Loads a player's stats and runs onLoaded on the main thread once they are ready. */
    public void load(UUID id, Runnable onLoaded) {
        PlayerStats stats = players.computeIfAbsent(id, key -> new PlayerStats());
        stats.onLoaded = onLoaded;
        writer.submit(() -> {
            try {
                Map<String, Long> stored = dao.load(id);
                Bukkit.getScheduler().runTask(plugin, () -> applyLoaded(id, stored));
            } catch (SQLException e) {
                plugin.getLogger().log(Level.SEVERE, "Failed to load progress for " + id, e);
            }
        });
    }

    private void applyLoaded(UUID id, Map<String, Long> stored) {
        PlayerStats stats = players.get(id);
        if (stats == null) {
            return;
        }
        for (Map.Entry<String, Long> entry : stored.entrySet()) {
            stats.values.merge(entry.getKey(), entry.getValue(), Long::sum);
        }
        stats.loaded = true;

        Runnable callback = stats.onLoaded;
        stats.onLoaded = null;
        if (callback != null) {
            callback.run();
        }

        if (stats.unloadWhenLoaded) {
            flush(id, stats);
            players.remove(id);
        }
    }

    /** Saves and forgets a player's stats. Called on quit. */
    public void unload(UUID id) {
        PlayerStats stats = players.get(id);
        if (stats == null) {
            return;
        }
        if (!stats.loaded) {
            stats.unloadWhenLoaded = true;
            return;
        }
        flush(id, stats);
        players.remove(id);
    }

    /** Writes every changed stat for loaded players. Called on a timer. */
    public void flushAll() {
        for (Map.Entry<UUID, PlayerStats> entry : players.entrySet()) {
            flush(entry.getKey(), entry.getValue());
        }
    }

    /** @return how many stat values have changed but are not saved yet. */
    public int unsavedCount() {
        int count = 0;
        for (PlayerStats stats : players.values()) {
            if (stats.loaded) {
                count += stats.dirty.size();
            }
        }
        return count;
    }

    private void flush(UUID id, PlayerStats stats) {
        if (!stats.loaded || stats.dirty.isEmpty()) {
            return;
        }
        Map<String, Long> snapshot = snapshot(stats);
        stats.dirty.clear();
        writer.submit(() -> {
            try {
                dao.save(id, snapshot);
            } catch (SQLException e) {
                plugin.getLogger().log(Level.SEVERE, "Failed to save progress for " + id, e);
            }
        });
    }

    private Map<String, Long> snapshot(PlayerStats stats) {
        Map<String, Long> out = new HashMap<>();
        for (String stat : stats.dirty) {
            out.put(stat, stats.values.getOrDefault(stat, 0L));
        }
        return out;
    }

    /** Stops the writer and saves everything. Called on plugin disable. */
    public void shutdown() {
        writer.shutdown();
        try {
            writer.awaitTermination(5, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        for (Map.Entry<UUID, PlayerStats> entry : players.entrySet()) {
            PlayerStats stats = entry.getValue();
            if (!stats.loaded || stats.dirty.isEmpty()) {
                continue;
            }
            try {
                dao.save(entry.getKey(), snapshot(stats));
            } catch (SQLException e) {
                plugin.getLogger().log(Level.SEVERE, "Failed to save progress on shutdown", e);
            }
        }
        players.clear();
    }
}
