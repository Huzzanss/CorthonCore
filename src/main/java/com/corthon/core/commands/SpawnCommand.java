package com.corthon.core.commands;

import com.corthon.core.CorthonCore;
import com.corthon.core.lang.Lang;
import com.corthon.core.managers.FeatureManager;
import com.corthon.core.managers.LocationManager;
import com.corthon.core.utils.MessageUtil;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Optional;

/**
 * /spawn: teleports to the spawn that an admin set.
 */
public final class SpawnCommand implements CommandExecutor {

    private final CorthonCore plugin;

    public SpawnCommand(CorthonCore plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            MessageUtil.send(sender, "error.player-only");
            return true;
        }
        if (!player.hasPermission("corthoncore.spawn")) {
            MessageUtil.send(player, "error.no-permission");
            return true;
        }

        if (plugin.getFeatureManager().isDisabled(FeatureManager.Feature.SPAWN)) {
            MessageUtil.send(player, "feature.spawn-disabled");
            return true;
        }

        Optional<Location> spawn = plugin.getLocationManager().get(LocationManager.SPAWN);
        if (spawn.isEmpty()) {
            MessageUtil.send(player, "spawn.not-set");
            return true;
        }
        plugin.getTeleportManager().teleport(player, spawn.get(), Lang.get("label.spawn"));
        return true;
    }
}
