package com.corthon.core.listeners;

import com.corthon.core.CorthonCore;
import com.corthon.core.gui.CorthonGui;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;

/**
 * Protects every plugin GUI: items cannot be taken, moved, or dragged, and button clicks
 * are limited by the anti-spam cooldown.
 */
public final class GuiListener implements Listener {

    private final CorthonCore plugin;

    public GuiListener(CorthonCore plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        Inventory top = event.getView().getTopInventory();
        if (!(top.getHolder() instanceof CorthonGui gui)) {
            return;
        }

        // Cancel every click so GUI items cannot be taken or moved
        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (event.getClickedInventory() != top) {
            return;
        }
        if (!plugin.getCooldownManager().tryUse(player.getUniqueId())) {
            return;
        }
        gui.handleClick(player, event.getSlot(), event.getClick());
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof CorthonGui) {
            event.setCancelled(true);
        }
    }
}
