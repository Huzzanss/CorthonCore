package com.corthon.core.commands;

import com.corthon.core.CorthonCore;
import com.corthon.core.gui.ServerWarpGui;
import com.corthon.core.utils.MessageUtil;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * /warps: opens the Server Warps menu.
 */
public final class WarpsCommand implements CommandExecutor {

    private final CorthonCore plugin;

    public WarpsCommand(CorthonCore plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            MessageUtil.send(sender, "error.player-only");
            return true;
        }
        if (!player.hasPermission("corthoncore.warps")) {
            MessageUtil.send(player, "error.no-permission");
            return true;
        }
        new ServerWarpGui(plugin).open(player);
        return true;
    }
}
