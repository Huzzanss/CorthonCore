package com.corthon.core.commands;

import com.corthon.core.CorthonCore;
import com.corthon.core.utils.MessageUtil;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

/**
 * /announcement &lt;title&gt; | &lt;subtitle&gt;
 * Same as /corthoncore admin announcement.
 */
public final class AnnouncementCommand implements CommandExecutor {

    private final CorthonCore plugin;

    public AnnouncementCommand(CorthonCore plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("corthoncore.admin")) {
            MessageUtil.send(sender, "error.no-permission");
            return true;
        }
        plugin.getAnnouncementManager().handle(sender, args, 0);
        return true;
    }
}
