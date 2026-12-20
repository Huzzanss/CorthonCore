package com.corthon.core.gui;

import com.corthon.core.CorthonCore;
import com.corthon.core.lang.Lang;
import com.corthon.core.utils.ItemBuilder;
import com.corthon.core.utils.MessageUtil;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;
import java.util.Map;

/**
 * Base class for all plugin GUIs. Each slot can have a click action.
 * Clicks and drags inside a GUI are always cancelled by GuiListener.
 */
public abstract class CorthonGui implements InventoryHolder {

    protected final CorthonCore plugin;
    private final Inventory inventory;
    private final Map<Integer, ClickAction> actions = new HashMap<>();

    protected CorthonGui(CorthonCore plugin, int rows, Component title) {
        this.plugin = plugin;
        this.inventory = Bukkit.createInventory(this, rows * 9, title);
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    public void open(Player player) {
        player.openInventory(inventory);
    }

    public void handleClick(Player player, int slot, ClickType type) {
        ClickAction action = actions.get(slot);
        if (action != null) {
            action.onClick(player, type);
        }
    }

    /** Places a clickable item. */
    protected void setButton(int slot, ItemStack item, ClickAction action) {
        inventory.setItem(slot, item);
        actions.put(slot, action);
    }

    /** Places a decorative item with no action. */
    protected void setItem(int slot, ItemStack item) {
        inventory.setItem(slot, item);
        actions.remove(slot);
    }

    /** Fills the outer edge of the GUI with filler glass. */
    protected void fillBorder() {
        int size = inventory.getSize();
        int rows = size / 9;
        for (int i = 0; i < size; i++) {
            int row = i / 9;
            int col = i % 9;
            if (row == 0 || row == rows - 1 || col == 0 || col == 8) {
                inventory.setItem(i, filler());
            }
        }
    }

    /** Fills one full row with filler glass. */
    protected void fillRow(int row) {
        for (int col = 0; col < 9; col++) {
            inventory.setItem(row * 9 + col, filler());
        }
    }

    protected static ItemStack filler() {
        return new ItemBuilder(Material.GRAY_STAINED_GLASS_PANE).name(" ").build();
    }

    protected static ItemStack closeButton() {
        return new ItemBuilder(Material.BARRIER).name(Lang.get("gui.close")).build();
    }

    protected static ItemStack backButton() {
        return new ItemBuilder(Material.OAK_DOOR).name(Lang.get("gui.back-hub")).build();
    }

    /** Closes the GUI and teleports the player to a location. */
    protected void teleportToLocation(Player player, Location location, String label) {
        if (location == null) {
            MessageUtil.send(player, "teleport.world-not-loaded");
            return;
        }
        player.closeInventory();
        plugin.getTeleportManager().teleport(player, location, label);
    }
}
