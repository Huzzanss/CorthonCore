package com.corthon.core.listeners;

import com.corthon.core.CorthonCore;
import com.corthon.core.gui.HubGui;
import com.corthon.core.lang.Lang;
import com.corthon.core.managers.FeatureManager;
import com.corthon.core.managers.ProgressTracker;
import com.corthon.core.utils.ItemBuilder;
import com.corthon.core.utils.MessageUtil;
import com.corthon.core.utils.SafeTeleportUtil;
import com.corthon.core.utils.TimeFormat;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;
import java.util.UUID;

/**
 * Join and quit handling: spawn, welcome messages, progress load and save, the Hub compass,
 * death counting, and cancelling a teleport countdown when the player moves.
 */
public final class PlayerListener implements Listener {

    private final CorthonCore plugin;
    private final NamespacedKey compassKey;

    public PlayerListener(CorthonCore plugin) {
        this.plugin = plugin;
        this.compassKey = new NamespacedKey(plugin, "hub_compass");
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        boolean firstTime = !player.hasPlayedBefore();

        plugin.getProgressTracker().load(player.getUniqueId(), () -> sendJoinMessage(player, firstTime));

        if (plugin.getConfigManager().isCompassEnabled()) {
            giveHubCompass(player);
        }
        // Every join (first time or returning) sends the player to spawn, if spawn is set
        if (!plugin.getFeatureManager().isDisabled(FeatureManager.Feature.SPAWN)) {
            plugin.getLocationManager().getSpawn().ifPresent(spawn ->
                    Bukkit.getScheduler().runTask(plugin, () -> sendToSpawn(player, spawn)));
        }
    }

    /** Runs once the player's progress has loaded, so the playtime shown is accurate. */
    private void sendJoinMessage(Player player, boolean firstTime) {
        if (!player.isOnline()) {
            return;
        }
        if (firstTime) {
            MessageUtil.sendPlain(player, "join.first-time", "name", player.getName());
            return;
        }
        long playtime = plugin.getProgressTracker().get(player.getUniqueId(), ProgressTracker.PLAYTIME);
        plugin.getPlayerWarpManager().countOwnWarpsAsync(player.getUniqueId(), warps -> {
            if (!player.isOnline()) {
                return;
            }
            MessageUtil.sendPlain(player, "join.returning",
                    "name", player.getName(),
                    "time", TimeFormat.format(playtime),
                    "warps", warps < 0 ? "-" : String.valueOf(warps));
        });
    }

    private void sendToSpawn(Player player, Location spawn) {
        if (!player.isOnline()) {
            return;
        }
        Location safe = SafeTeleportUtil.findSafeLocation(spawn);
        if (safe == null) {
            plugin.getLogger().warning("Spawn location is not safe (lava or no free space), player was not sent to spawn.");
            return;
        }
        player.teleportAsync(safe);
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        plugin.getProgressTracker().add(event.getEntity().getUniqueId(), ProgressTracker.DEATHS, 1);
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        if (!isHubCompass(event.getItem())) {
            return;
        }

        event.setCancelled(true);
        Player player = event.getPlayer();
        if (!player.hasPermission("corthoncore.hub")) {
            return;
        }
        if (!plugin.getCooldownManager().tryUse(player.getUniqueId())) {
            return;
        }
        new HubGui(plugin).open(player);
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        if (event.getTo() == null) {
            return;
        }
        plugin.getTeleportManager().handleMove(event.getPlayer(), event.getTo());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        plugin.getTeleportManager().cancel(id);
        plugin.getCooldownManager().remove(id);
        plugin.getProgressTracker().unload(id);
    }

    private void giveHubCompass(Player player) {
        PlayerInventory inventory = player.getInventory();
        for (ItemStack stack : inventory.getContents()) {
            if (isHubCompass(stack)) {
                return;
            }
        }

        ItemStack compass = new ItemBuilder(Material.COMPASS)
                .name(Lang.get("compass.name"))
                .lore(List.of(Lang.get("compass.lore")))
                .marker(compassKey)
                .build();

        int slot = plugin.getConfigManager().getCompassSlot();
        ItemStack current = inventory.getItem(slot);
        if (current == null || current.getType().isAir()) {
            inventory.setItem(slot, compass);
        } else {
            inventory.addItem(compass);
        }
    }

    private boolean isHubCompass(ItemStack item) {
        if (item == null || item.getType() != Material.COMPASS) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        return meta != null && meta.getPersistentDataContainer().has(compassKey, PersistentDataType.BYTE);
    }
}
