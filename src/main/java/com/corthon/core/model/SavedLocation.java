package com.corthon.core.model;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

/**
 * A named location saved by an admin, such as "spawn" or "hub:world_survival".
 */
public record SavedLocation(String name, String world, double x, double y, double z, float yaw, float pitch) {

    public static SavedLocation of(String name, Location location) {
        return new SavedLocation(
                name,
                location.getWorld().getName(),
                location.getX(),
                location.getY(),
                location.getZ(),
                location.getYaw(),
                location.getPitch()
        );
    }

    /**
     * @return the location, or null if its world is not loaded on this server.
     */
    public Location toLocation() {
        World bukkitWorld = Bukkit.getWorld(world);
        return bukkitWorld == null ? null : new Location(bukkitWorld, x, y, z, yaw, pitch);
    }
}
