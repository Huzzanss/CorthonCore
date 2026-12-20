package com.corthon.core.managers;

import com.corthon.core.CorthonCore;
import com.corthon.core.lang.Lang;
import com.corthon.core.utils.MessageUtil;
import com.corthon.core.utils.SafeTeleportUtil;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Handles teleports: the countdown (warmup), cancelling when the player moves,
 * the safe-location check, and sending players to another server (PROXY mode).
 */
public final class TeleportManager {

    private record Pending(BukkitTask task, Location start) {
    }

    private final CorthonCore plugin;
    private final ConfigManager config;
    private final Map<UUID, Pending> pending = new HashMap<>();

    public TeleportManager(CorthonCore plugin, ConfigManager config) {
        this.plugin = plugin;
        this.config = config;
    }

    /** Teleports within this server (MULTIVERSE mode). */
    public void teleport(Player player, Location target, String label) {
        startWarmup(player, label, () -> {
            Location safe = SafeTeleportUtil.findSafeLocation(target);
            if (safe == null) {
                MessageUtil.send(player, "teleport.unsafe");
                return;
            }
            player.teleportAsync(safe).thenAccept(success -> {
                if (Boolean.TRUE.equals(success)) {
                    MessageUtil.send(player, "teleport.success", "target", label);
                } else {
                    MessageUtil.send(player, "teleport.failed");
                }
            });
        });
    }

    /** Sends the player to another server through the BungeeCord plugin message (PROXY mode). */
    public void connect(Player player, String server, String label) {
        startWarmup(player, label, () -> {
            try (ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                 DataOutputStream out = new DataOutputStream(bytes)) {
                out.writeUTF("Connect");
                out.writeUTF(server);
                out.flush();
                player.sendPluginMessage(plugin, "BungeeCord", bytes.toByteArray());
                MessageUtil.send(player, "teleport.connecting", "target", label);
            } catch (IOException e) {
                plugin.getLogger().warning("Failed to send BungeeCord plugin message: " + e.getMessage());
            }
        });
    }

    private void startWarmup(Player player, String label, Runnable action) {
        UUID id = player.getUniqueId();
        cancel(id);

        int seconds = config.getWarmupSeconds();
        if (seconds <= 0) {
            action.run();
            return;
        }

        Location start = player.getLocation();
        BukkitTask task = new BukkitRunnable() {
            private int remaining = seconds;

            @Override
            public void run() {
                Player online = Bukkit.getPlayer(id);
                if (online == null) {
                    pending.remove(id);
                    cancel();
                    return;
                }
                if (remaining <= 0) {
                    pending.remove(id);
                    cancel();
                    action.run();
                    return;
                }
                online.sendActionBar(MessageUtil.color(
                        Lang.get("teleport.warmup", "target", label, "seconds", remaining)));
                remaining--;
            }
        }.runTaskTimer(plugin, 0L, 20L);

        pending.put(id, new Pending(task, start));
    }

    /** Called from PlayerMoveEvent. Cancels the warmup if the player's block position changes. */
    public void handleMove(Player player, Location to) {
        Pending entry = pending.get(player.getUniqueId());
        if (entry == null) {
            return;
        }
        Location start = entry.start();
        if (start.getBlockX() != to.getBlockX()
                || start.getBlockY() != to.getBlockY()
                || start.getBlockZ() != to.getBlockZ()) {
            cancel(player.getUniqueId());
            MessageUtil.send(player, "teleport.cancelled-moved");
        }
    }

    public boolean hasPending(UUID id) {
        return pending.containsKey(id);
    }

    public void cancel(UUID id) {
        Pending entry = pending.remove(id);
        if (entry != null) {
            entry.task().cancel();
        }
    }

    public void cancelAll() {
        for (Pending entry : pending.values()) {
            entry.task().cancel();
        }
        pending.clear();
    }
}
