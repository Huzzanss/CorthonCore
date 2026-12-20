package com.corthon.core.model;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;

import java.util.List;

/**
 * An official server warp created by an admin (read from config.yml).
 */
public record ServerWarp(String name, Material icon, int slot, String world,
                         double x, double y, double z, float yaw, float pitch, List<String> lore) {

    /**
     * @return the warp location, or null if its world is not loaded on this server.
     */
    public Location toLocation() {
        World bukkitWorld = Bukkit.getWorld(world);
        return bukkitWorld == null ? null : new Location(bukkitWorld, x, y, z, yaw, pitch);
    }
}
