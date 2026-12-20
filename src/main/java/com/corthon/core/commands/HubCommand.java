package com.corthon.core.commands;

import com.corthon.core.CorthonCore;
import com.corthon.core.gui.HubGui;
import com.corthon.core.managers.FeatureManager;
import com.corthon.core.lang.Lang;
import com.corthon.core.utils.MessageUtil;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Optional;

/**
 * /hub: teleports to the hub of the world the player is in.
 * If that world has no hub yet, the Hub menu opens instead.
 */
public final class HubCommand implements CommandExecutor {

    private final CorthonCore plugin;

    public HubCommand(CorthonCore plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            MessageUtil.send(sender, "error.player-only");
            return true;
        }
        if (!player.hasPermission("corthoncore.hub")) {
            MessageUtil.send(player, "error.no-permission");
            return true;
        }

        if (plugin.getFeatureManager().isDisabled(FeatureManager.Feature.HUB)) {
            MessageUtil.send(player, "feature.hub-disabled");
            return true;
        }

        Optional<Location> hub = plugin.getLocationManager().getHub(player.getWorld().getName());
        if (hub.isPresent()) {
            plugin.getTeleportManager().teleport(player, hub.get(), Lang.get("label.hub"));
        } else {
            new HubGui(plugin).open(player);
        }
        return true;
    }
}
