package com.corthon.core.commands;

import com.corthon.core.CorthonCore;
import com.corthon.core.utils.MessageUtil;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * /pwarp              -> open the Player Warps menu
 * /pwarp set <name>   -> save your current location
 * /pwarp delete <name> -> delete one of your own warps
 */
public final class PlayerWarpCommand implements CommandExecutor, TabCompleter {

    private static final Pattern NAME_PATTERN = Pattern.compile("^[A-Za-z0-9_]{3,16}$");

    private final CorthonCore plugin;

    public PlayerWarpCommand(CorthonCore plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            MessageUtil.send(sender, "error.player-only");
            return true;
        }
        if (!player.hasPermission("corthoncore.pwarp.use")) {
            MessageUtil.send(player, "error.no-permission");
            return true;
        }

        if (args.length == 0) {
            plugin.getPlayerWarpManager().openGuiAsync(player, 0);
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "set" -> {
                if (args.length < 2) {
                    MessageUtil.send(player, "pwarp.usage");
                } else {
                    handleSet(player, args[1]);
                }
            }
            case "delete", "del" -> {
                if (args.length < 2) {
                    MessageUtil.send(player, "pwarp.usage");
                } else {
                    handleDelete(player, args[1]);
                }
            }
            default -> MessageUtil.send(player, "pwarp.usage");
        }
        return true;
    }

    private void handleSet(Player player, String name) {
        if (!player.hasPermission("corthoncore.pwarp.set")) {
            MessageUtil.send(player, "error.no-permission");
            return;
        }
        if (!NAME_PATTERN.matcher(name).matches()) {
            MessageUtil.send(player, "pwarp.name-invalid");
            return;
        }
        if (plugin.getConfigManager().isBlacklistedWorld(player.getWorld().getName())) {
            MessageUtil.send(player, "pwarp.world-blacklisted");
            return;
        }
        plugin.getPlayerWarpManager().setWarpAsync(player, name);
    }

    private void handleDelete(Player player, String name) {
        if (!player.hasPermission("corthoncore.pwarp.delete")) {
            MessageUtil.send(player, "error.no-permission");
            return;
        }
        if (!NAME_PATTERN.matcher(name).matches()) {
            MessageUtil.send(player, "pwarp.name-invalid");
            return;
        }
        plugin.getPlayerWarpManager().deleteWarpAsync(player, name);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            String input = args[0].toLowerCase(Locale.ROOT);
            return List.of("set", "delete").stream()
                    .filter(option -> option.startsWith(input))
                    .toList();
        }
        return List.of();
    }
}
