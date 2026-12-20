package com.corthon.core.gui;

import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;

/**
 * Action run when a GUI button is clicked. The click type tells left click from right click.
 */
@FunctionalInterface
public interface ClickAction {
    void onClick(Player player, ClickType type);
}
