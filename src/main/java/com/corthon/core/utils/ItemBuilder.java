package com.corthon.core.utils;

import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

/**
 * Small builder for ItemStacks with a display name, lore, and an optional marker.
 */
public final class ItemBuilder {

    private final ItemStack item;
    private final ItemMeta meta;

    public ItemBuilder(Material material) {
        this.item = new ItemStack(material);
        this.meta = item.getItemMeta();
    }

    public ItemBuilder name(String name) {
        if (meta != null) {
            meta.displayName(MessageUtil.item(name));
        }
        return this;
    }

    public ItemBuilder lore(List<String> lines) {
        if (meta != null) {
            List<Component> out = new ArrayList<>();
            for (String line : lines) {
                out.add(MessageUtil.item(line));
            }
            meta.lore(out);
        }
        return this;
    }

    /** Sets the owner of a player head. Only applies to PLAYER_HEAD. */
    public ItemBuilder skull(OfflinePlayer owner) {
        if (meta instanceof SkullMeta skull) {
            skull.setOwningPlayer(owner);
        }
        return this;
    }

    /** Marks the item in its PersistentDataContainer so it can be recognized later. */
    public ItemBuilder marker(NamespacedKey key) {
        if (meta != null) {
            meta.getPersistentDataContainer().set(key, PersistentDataType.BYTE, (byte) 1);
        }
        return this;
    }

    public ItemStack build() {
        if (meta != null) {
            item.setItemMeta(meta);
        }
        return item;
    }
}
