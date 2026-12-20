package com.corthon.core.model;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

import java.util.Locale;
import java.util.UUID;

/**
 * A row in the player_warps table.
 * warpKey is built from the owner's UUID and the lowercase name, so it stays UNIQUE.
 */
public record PlayerWarp(long id, String warpKey, String displayName, UUID ownerUuid, String ownerName,
                         String world, double x, double y, double z, float yaw, float pitch, long createdAt) {

    public static String keyOf(UUID owner, String name) {
        return owner + ":" + name.toLowerCase(Locale.ROOT);
    }

    /**
     * @return the warp location, or null if its world is not loaded on this server.
     */
    public Location toLocation() {
        World bukkitWorld = Bukkit.getWorld(world);
        return bukkitWorld == null ? null : new Location(bukkitWorld, x, y, z, yaw, pitch);
    }
}
