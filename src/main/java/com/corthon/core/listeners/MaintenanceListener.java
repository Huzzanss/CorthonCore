package com.corthon.core.listeners;

import com.corthon.core.CorthonCore;
import com.corthon.core.utils.MessageUtil;
import com.corthon.core.lang.Lang;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.server.ServerListPingEvent;

/**
 * Maintenance mode: refuses non-whitelisted players at login and shows a maintenance MOTD in the server list.
 */
public final class MaintenanceListener implements Listener {

    private final CorthonCore plugin;

    public MaintenanceListener(CorthonCore plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        if (!plugin.getMaintenanceManager().isEnabled()) {
            return;
        }
        if (plugin.getMaintenanceManager().isWhitelisted(event.getUniqueId())) {
            return;
        }
        event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_WHITELIST,
                MessageUtil.color(Lang.get("maintenance.kick")));
    }

    @EventHandler
    public void onPing(ServerListPingEvent event) {
        if (!plugin.getMaintenanceManager().isEnabled()) {
            return;
        }
        event.motd(MessageUtil.color(plugin.getConfig().getString("maintenance.motd",
                "&cServer is under maintenance.")));
    }
}
