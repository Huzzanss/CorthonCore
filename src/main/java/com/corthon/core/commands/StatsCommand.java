package com.corthon.core.commands;

import com.corthon.core.CorthonCore;
import com.corthon.core.lang.Lang;
import com.corthon.core.managers.ProgressTracker;
import com.corthon.core.utils.MessageUtil;
import com.corthon.core.utils.TimeFormat;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.UUID;

/**
 * /stats: shows your playtime, Player Warps, passport stamps, stars, and deaths.
 */
public final class StatsCommand implements CommandExecutor {

    private final CorthonCore plugin;

    public StatsCommand(CorthonCore plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            MessageUtil.send(sender, "error.player-only");
            return true;
        }
        if (!player.hasPermission("corthoncore.stats")) {
            MessageUtil.send(player, "error.no-permission");
            return true;
        }

        UUID id = player.getUniqueId();
        ProgressTracker progress = plugin.getProgressTracker();
        long playtime = progress.get(id, ProgressTracker.PLAYTIME);
        long deaths = progress.get(id, ProgressTracker.DEATHS);

        plugin.getPlayerWarpManager().countOwnWarpsAsync(id, warps -> {
            if (!player.isOnline()) {
                return;
            }
            MessageUtil.sendText(player, Lang.get("stats.title"));
            MessageUtil.sendText(player, Lang.get("stats.playtime", "time", TimeFormat.format(playtime)));
            MessageUtil.sendText(player, Lang.get("stats.warps", "count", warps < 0 ? "-" : String.valueOf(warps)));
            // Passport stamps and stars are not built yet, so they are always 0 for now
            MessageUtil.sendText(player, Lang.get("stats.stamps", "count", 0));
            MessageUtil.sendText(player, Lang.get("stats.stars", "count", 0));
            MessageUtil.sendText(player, Lang.get("stats.deaths", "count", deaths));
        });
        return true;
    }
}
