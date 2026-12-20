package com.corthon.core.managers;

import com.corthon.core.CorthonCore;
import com.corthon.core.database.PlayerWarpDao;
import com.corthon.core.gui.PlayerWarpGui;
import com.corthon.core.model.PlayerWarp;
import com.corthon.core.utils.MessageUtil;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.sql.SQLException;
import java.util.List;
import java.util.UUID;
import java.util.function.IntConsumer;
import java.util.logging.Level;

/**
 * Player Warp logic. Database access runs async, and results go back to the main thread.
 */
public final class PlayerWarpManager {

    public static final int PAGE_SIZE = 45;

    private final CorthonCore plugin;
    private final ConfigManager config;
    private final PlayerWarpDao dao;

    public PlayerWarpManager(CorthonCore plugin, ConfigManager config, PlayerWarpDao dao) {
        this.plugin = plugin;
        this.config = config;
        this.dao = dao;
    }

    /** Opens the Player Warps GUI for a page (0 is the first page). */
    public void openGuiAsync(Player player, int page) {
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                int total = dao.countAll();
                int pages = Math.max(1, (int) Math.ceil(total / (double) PAGE_SIZE));
                int safePage = Math.max(0, Math.min(page, pages - 1));
                List<PlayerWarp> warps = dao.findPage(safePage * PAGE_SIZE, PAGE_SIZE);

                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (player.isOnline()) {
                        new PlayerWarpGui(plugin, safePage, pages, total, warps).open(player);
                    }
                });
            } catch (SQLException e) {
                plugin.getLogger().log(Level.SEVERE, "Failed to load Player Warps", e);
                runSync(player, "pwarp.open-failed");
            }
        });
    }

    /** Saves the player's current location as a Player Warp (creates it or updates it). */
    public void setWarpAsync(Player player, String name) {
        UUID uuid = player.getUniqueId();
        String ownerName = player.getName();
        Location loc = player.getLocation();
        String worldName = loc.getWorld().getName();
        int maxWarps = config.getDefaultMaxPlayerWarps();

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                String key = PlayerWarp.keyOf(uuid, name);
                boolean exists = dao.findByWarpKey(key).isPresent();

                if (!exists && dao.countByOwner(uuid) >= maxWarps) {
                    runSync(player, "pwarp.limit-reached", "max", maxWarps);
                    return;
                }

                PlayerWarp warp = new PlayerWarp(
                        0L,
                        key,
                        name,
                        uuid,
                        ownerName,
                        worldName,
                        loc.getX(),
                        loc.getY(),
                        loc.getZ(),
                        loc.getYaw(),
                        loc.getPitch(),
                        System.currentTimeMillis()
                );
                dao.upsert(warp);

                runSync(player, exists ? "pwarp.updated" : "pwarp.created", "name", name);
            } catch (SQLException e) {
                plugin.getLogger().log(Level.SEVERE, "Failed to save Player Warp", e);
                runSync(player, "pwarp.save-failed");
            }
        });
    }

    /** Deletes one of the player's own Player Warps. */
    public void deleteWarpAsync(Player player, String name) {
        UUID uuid = player.getUniqueId();
        String key = PlayerWarp.keyOf(uuid, name);

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                boolean removed = dao.deleteByWarpKey(key);
                if (removed) {
                    runSync(player, "pwarp.deleted", "name", name);
                } else {
                    runSync(player, "pwarp.not-found", "name", name);
                }
            } catch (SQLException e) {
                plugin.getLogger().log(Level.SEVERE, "Failed to delete Player Warp", e);
                runSync(player, "pwarp.delete-failed");
            }
        });
    }

    /** Counts a player's own Player Warps. The callback gets -1 if the count fails. */
    public void countOwnWarpsAsync(UUID owner, IntConsumer callback) {
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                int count = dao.countByOwner(owner);
                Bukkit.getScheduler().runTask(plugin, () -> callback.accept(count));
            } catch (SQLException e) {
                plugin.getLogger().log(Level.SEVERE, "Failed to count Player Warps", e);
                Bukkit.getScheduler().runTask(plugin, () -> callback.accept(-1));
            }
        });
    }

    private void runSync(Player player, String key, Object... placeholders) {
        Bukkit.getScheduler().runTask(plugin, () -> MessageUtil.send(player, key, placeholders));
    }
}
