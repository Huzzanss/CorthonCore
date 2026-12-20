package com.corthon.core.utils;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;

import java.util.EnumSet;
import java.util.Set;

/**
 * Basic checks that a teleport destination is safe:
 * - the feet and head are not inside a solid block
 * - the player is not on, or inside, lava or fire
 * If the spot is unsafe, it searches up to 3 blocks above.
 */
public final class SafeTeleportUtil {

    private static final int MAX_SEARCH_UP = 3;
    private static final Set<Material> DANGEROUS = EnumSet.of(
            Material.LAVA,
            Material.FIRE,
            Material.SOUL_FIRE,
            Material.MAGMA_BLOCK
    );

    private SafeTeleportUtil() {
    }

    /**
     * @return a safe location, or null if none was found.
     */
    public static Location findSafeLocation(Location target) {
        World world = target.getWorld();
        if (world == null) {
            return null;
        }
        int x = target.getBlockX();
        int y = target.getBlockY();
        int z = target.getBlockZ();

        for (int dy = 0; dy <= MAX_SEARCH_UP; dy++) {
            int checkY = y + dy;
            if (isSafe(world, x, checkY, z)) {
                if (dy == 0) {
                    return target.clone();
                }
                return new Location(world, x + 0.5, checkY, z + 0.5, target.getYaw(), target.getPitch());
            }
        }
        return null;
    }

    private static boolean isSafe(World world, int x, int y, int z) {
        if (y <= world.getMinHeight() || y + 2 >= world.getMaxHeight()) {
            return false;
        }
        Block feet = world.getBlockAt(x, y, z);
        Block head = world.getBlockAt(x, y + 1, z);
        Block below = world.getBlockAt(x, y - 1, z);

        // The player must not be stuck inside a solid block
        if (feet.getType().isSolid() || head.getType().isSolid()) {
            return false;
        }
        // The player must not be standing on, or inside, lava or fire
        return !DANGEROUS.contains(feet.getType())
                && !DANGEROUS.contains(head.getType())
                && !DANGEROUS.contains(below.getType());
    }
}
