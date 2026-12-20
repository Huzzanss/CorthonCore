package com.corthon.core.model;

import org.bukkit.Material;

import java.util.List;

/**
 * A button for a world or server in the Hub menu (read from config.yml).
 */
public record HubItem(String name, Material icon, int slot, String world, String server, List<String> lore) {
}
