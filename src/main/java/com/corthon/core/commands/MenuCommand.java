package com.corthon.core.commands;

import com.corthon.core.CorthonCore;
import com.corthon.core.gui.HubGui;
import com.corthon.core.utils.MessageUtil;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * /menu: always opens the Hub menu (worlds, servers, and warps).
 */
public final class MenuCommand implements CommandExecutor {

    private final CorthonCore plugin;

    public MenuCommand(CorthonCore plugin) {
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
        new HubGui(plugin).open(player);
        return true;
    }
}
