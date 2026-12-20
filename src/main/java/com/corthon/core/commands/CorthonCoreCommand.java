package com.corthon.core.commands;

import com.corthon.core.CorthonCore;
import com.corthon.core.discord.DiscordNotifier;
import com.corthon.core.lang.Lang;
import com.corthon.core.managers.FeatureManager;
import com.corthon.core.managers.LocationManager;
import com.corthon.core.managers.MaintenanceManager;
import com.corthon.core.managers.ScheduleManager;
import com.corthon.core.model.SavedLocation;
import com.corthon.core.utils.MessageUtil;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.io.File;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * All admin commands live under /corthoncore admin:
 *   set spawn | set hub                       -> save spawn, or the hub of your world
 *   remove spawn | remove hub                 -> remove spawn, or the hub of your world
 *   info                                      -> show spawn and every hub
 *   status                                    -> server and plugin health
 *   maintenance on|off                        -> turn maintenance mode on or off
 *   maintenance whitelist add|remove|list     -> manage the maintenance whitelist
 *   restart <minutes>|cancel                  -> announce a restart countdown
 *   announcement &lt;title&gt; | &lt;subtitle&gt;     -> title announcement (also /announcement)
 *   discord test &lt;channel&gt;                 -> send a test message to a Discord channel
 *   reload                                    -> reload config.yml and lang.yml
 */
public final class CorthonCoreCommand implements CommandExecutor, TabCompleter {

    private static final List<String> ACTIONS = List.of(
            "set", "remove", "info", "status", "maintenance", "restart",
            "announcement", "discord", "disable", "enable", "reload");
    private static final List<String> TARGETS = List.of("spawn", "hub");

    private final CorthonCore plugin;

    public CorthonCoreCommand(CorthonCore plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0 || !args[0].equalsIgnoreCase("admin")) {
            MessageUtil.send(sender, "admin.root-usage");
            return true;
        }
        if (!sender.hasPermission("corthoncore.admin")) {
            MessageUtil.send(sender, "error.no-permission");
            return true;
        }
        if (args.length < 2) {
            sendAdminHelp(sender);
            return true;
        }

        switch (args[1].toLowerCase(Locale.ROOT)) {
            case "set" -> handleSet(sender, args);
            case "remove" -> handleRemove(sender, args);
            case "info" -> handleInfo(sender);
            case "status" -> handleStatus(sender);
            case "maintenance" -> handleMaintenance(sender, args);
            case "restart" -> handleRestart(sender, args);
            case "announcement" -> plugin.getAnnouncementManager().handle(sender, args, 2);
            case "discord" -> handleDiscord(sender, args);
            case "disable" -> handleFeature(sender, args, true);
            case "enable" -> handleFeature(sender, args, false);
            case "reload" -> handleReload(sender);
            default -> sendAdminHelp(sender);
        }
        return true;
    }

    private void handleSet(CommandSender sender, String[] args) {
        Optional<String> target = parseTarget(args);
        if (target.isEmpty()) {
            MessageUtil.send(sender, "admin.set-usage");
            return;
        }
        if (!(sender instanceof Player player)) {
            MessageUtil.send(sender, "error.player-only");
            return;
        }

        String key;
        String displayName;
        if (target.get().equals("spawn")) {
            key = LocationManager.SPAWN;
            displayName = Lang.get("label.spawn");
        } else {
            String world = player.getWorld().getName();
            key = LocationManager.hubKey(world);
            displayName = Lang.get("label.hub-world", "world", world);
        }

        try {
            plugin.getLocationManager().set(key, player.getLocation());
            MessageUtil.send(player, "admin.saved", "label", displayName);
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to save location " + key + ": " + e.getMessage());
            MessageUtil.send(player, "admin.save-failed");
        }
    }

    private void handleRemove(CommandSender sender, String[] args) {
        Optional<String> target = parseTarget(args);
        if (target.isEmpty()) {
            MessageUtil.send(sender, "admin.remove-usage");
            return;
        }

        String key;
        String displayName;
        if (target.get().equals("spawn")) {
            key = LocationManager.SPAWN;
            displayName = Lang.get("label.spawn");
        } else {
            if (!(sender instanceof Player player)) {
                MessageUtil.send(sender, "admin.remove-needs-player");
                return;
            }
            String world = player.getWorld().getName();
            key = LocationManager.hubKey(world);
            displayName = Lang.get("label.hub-world", "world", world);
        }

        try {
            if (plugin.getLocationManager().remove(key)) {
                MessageUtil.send(sender, "admin.removed", "label", displayName);
            } else {
                MessageUtil.send(sender, "admin.not-set", "label", displayName);
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to remove location " + key + ": " + e.getMessage());
            MessageUtil.send(sender, "admin.remove-failed");
        }
    }

    private void handleInfo(CommandSender sender) {
        Optional<SavedLocation> spawn = plugin.getLocationManager().find(LocationManager.SPAWN);
        MessageUtil.sendText(sender, describe(Lang.get("label.spawn"), spawn));

        List<SavedLocation> hubs = plugin.getLocationManager().findAllHubs();
        if (hubs.isEmpty()) {
            MessageUtil.sendText(sender, Lang.get("admin.info-hub-none"));
        } else {
            for (SavedLocation hub : hubs) {
                MessageUtil.sendText(sender,
                        describe(Lang.get("label.hub-world", "world", hub.world()), Optional.of(hub)));
            }
        }
    }

    /** /corthoncore admin status: TPS, players, database size, Discord queue, and unsaved progress. */
    private void handleStatus(CommandSender sender) {
        double[] tps = Bukkit.getTPS();
        File dataFolder = plugin.getDataFolder();
        long bytes = new File(dataFolder, "database.db").length()
                + new File(dataFolder, "database.db-wal").length();

        MessageUtil.sendText(sender, Lang.get("status.header"));
        MessageUtil.sendText(sender, Lang.get("status.tps",
                "tps", String.format(Locale.ROOT, "%.2f / %.2f / %.2f", tps[0], tps[1], tps[2])));
        MessageUtil.sendText(sender, Lang.get("status.players",
                "online", Bukkit.getOnlinePlayers().size(), "max", Bukkit.getMaxPlayers()));
        MessageUtil.sendText(sender, Lang.get("status.database",
                "size", String.format(Locale.ROOT, "%.2f MB", bytes / 1048576.0)));
        MessageUtil.sendText(sender, Lang.get("status.discord-queue",
                "count", plugin.getDiscordNotifier().pendingCount()));
        MessageUtil.sendText(sender, Lang.get("status.progress-unsaved",
                "count", plugin.getProgressTracker().unsavedCount()));
    }

    private void handleMaintenance(CommandSender sender, String[] args) {
        if (args.length < 3) {
            MessageUtil.send(sender, "maintenance.usage");
            return;
        }
        MaintenanceManager maintenance = plugin.getMaintenanceManager();
        try {
            switch (args[2].toLowerCase(Locale.ROOT)) {
                case "on" -> {
                    maintenance.setEnabled(true);
                    MessageUtil.send(sender, "maintenance.enabled");
                }
                case "off" -> {
                    maintenance.setEnabled(false);
                    MessageUtil.send(sender, "maintenance.disabled");
                }
                case "whitelist" -> handleWhitelist(sender, args);
                default -> MessageUtil.send(sender, "maintenance.usage");
            }
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to save maintenance settings: " + e.getMessage());
            MessageUtil.send(sender, "maintenance.save-failed");
        }
    }

    /** args: admin maintenance whitelist add|remove|list [player] */
    private void handleWhitelist(CommandSender sender, String[] args) throws SQLException {
        MaintenanceManager maintenance = plugin.getMaintenanceManager();
        if (args.length < 4) {
            MessageUtil.send(sender, "maintenance.whitelist-usage");
            return;
        }
        switch (args[3].toLowerCase(Locale.ROOT)) {
            case "list" -> {
                Map<UUID, String> entries = maintenance.whitelistEntries();
                if (entries.isEmpty()) {
                    MessageUtil.send(sender, "maintenance.whitelist-empty");
                } else {
                    for (String name : entries.values()) {
                        MessageUtil.sendText(sender, Lang.get("maintenance.whitelist-line", "name", name));
                    }
                }
            }
            case "add" -> {
                if (args.length < 5) {
                    MessageUtil.send(sender, "maintenance.whitelist-usage");
                    return;
                }
                // Only players who have joined before are in the cache
                OfflinePlayer target = Bukkit.getOfflinePlayerIfCached(args[4]);
                if (target == null) {
                    MessageUtil.send(sender, "maintenance.player-unknown");
                    return;
                }
                maintenance.whitelistAdd(target.getUniqueId(), args[4]);
                MessageUtil.send(sender, "maintenance.whitelist-added", "name", args[4]);
            }
            case "remove" -> {
                if (args.length < 5) {
                    MessageUtil.send(sender, "maintenance.whitelist-usage");
                    return;
                }
                Optional<UUID> id = maintenance.whitelistEntries().entrySet().stream()
                        .filter(entry -> entry.getValue().equalsIgnoreCase(args[4]))
                        .map(Map.Entry::getKey)
                        .findFirst();
                if (id.isEmpty()) {
                    MessageUtil.send(sender, "maintenance.whitelist-missing", "name", args[4]);
                    return;
                }
                maintenance.whitelistRemove(id.get());
                MessageUtil.send(sender, "maintenance.whitelist-removed", "name", args[4]);
            }
            default -> MessageUtil.send(sender, "maintenance.whitelist-usage");
        }
    }

    /** /corthoncore admin restart <minutes> or restart cancel */
    private void handleRestart(CommandSender sender, String[] args) {
        if (args.length < 3) {
            MessageUtil.send(sender, "restart.usage");
            return;
        }
        ScheduleManager schedule = plugin.getScheduleManager();
        if (args[2].equalsIgnoreCase("cancel")) {
            MessageUtil.send(sender, schedule.cancelRestart() ? "restart.cancelled" : "restart.none");
            return;
        }

        int minutes;
        try {
            minutes = Integer.parseInt(args[2]);
        } catch (NumberFormatException e) {
            MessageUtil.send(sender, "restart.usage");
            return;
        }
        if (minutes < 1 || minutes > 1440) {
            MessageUtil.send(sender, "restart.usage");
            return;
        }
        schedule.scheduleRestart(minutes);
        MessageUtil.send(sender, "restart.scheduled", "minutes", minutes);
    }

    private void handleDiscord(CommandSender sender, String[] args) {
        if (args.length < 4 || !args[2].equalsIgnoreCase("test")) {
            MessageUtil.send(sender, "discord.test-usage");
            return;
        }
        String channelName = args[3];
        Optional<DiscordNotifier.Channel> channel = DiscordNotifier.Channel.fromKey(channelName);
        if (channel.isEmpty()) {
            MessageUtil.send(sender, "discord.test-usage");
            return;
        }

        DiscordNotifier discord = plugin.getDiscordNotifier();
        if (!discord.isEnabled()) {
            MessageUtil.send(sender, "discord.disabled");
            return;
        }
        if (!discord.isReady(channel.get())) {
            MessageUtil.send(sender, "discord.not-configured", "channel", channelName);
            return;
        }

        discord.test(channel.get(), Lang.get("discord.test-message"))
                .thenAccept(ok -> Bukkit.getScheduler().runTask(plugin, () ->
                        MessageUtil.send(sender, ok ? "discord.test-ok" : "discord.test-failed",
                                "channel", channelName)));
    }

    private String describe(String label, Optional<SavedLocation> saved) {
        if (saved.isEmpty()) {
            return Lang.get("admin.info-unset", "label", label);
        }
        SavedLocation loc = saved.get();
        return Lang.get("admin.info-line",
                "label", label,
                "world", loc.world(),
                "x", String.format(Locale.ROOT, "%.1f", loc.x()),
                "y", String.format(Locale.ROOT, "%.1f", loc.y()),
                "z", String.format(Locale.ROOT, "%.1f", loc.z()));
    }

    /** /corthoncore admin disable|enable spawn|hub|selector */
    private void handleFeature(CommandSender sender, String[] args, boolean disable) {
        if (args.length < 3) {
            MessageUtil.send(sender, "feature.usage");
            return;
        }
        Optional<FeatureManager.Feature> feature = FeatureManager.Feature.fromKey(args[2]);
        if (feature.isEmpty()) {
            MessageUtil.send(sender, "feature.usage");
            return;
        }
        String name = Lang.get("feature.name-" + feature.get().key());
        try {
            plugin.getFeatureManager().setDisabled(feature.get(), disable);
            MessageUtil.send(sender, disable ? "feature.disabled" : "feature.enabled", "feature", name);
        } catch (SQLException e) {
            plugin.getLogger().severe("Failed to save feature setting: " + e.getMessage());
            MessageUtil.send(sender, "feature.save-failed");
        }
    }

    private void handleReload(CommandSender sender) {
        plugin.getConfigManager().load();
        Lang.load(plugin);
        plugin.getDiscordNotifier().reload();
        plugin.getScheduleManager().startTips();
        plugin.getDiscordStatusManager().start();
        MessageUtil.send(sender, "admin.reloaded");
    }

    private Optional<String> parseTarget(String[] args) {
        if (args.length < 3) {
            return Optional.empty();
        }
        String target = args[2].toLowerCase(Locale.ROOT);
        return TARGETS.contains(target) ? Optional.of(target) : Optional.empty();
    }

    private void sendAdminHelp(CommandSender sender) {
        MessageUtil.send(sender, "admin.help-header");
        MessageUtil.sendText(sender, Lang.get("admin.help-set"));
        MessageUtil.sendText(sender, Lang.get("admin.help-remove"));
        MessageUtil.sendText(sender, Lang.get("admin.help-info"));
        MessageUtil.sendText(sender, Lang.get("admin.help-status"));
        MessageUtil.sendText(sender, Lang.get("admin.help-maintenance"));
        MessageUtil.sendText(sender, Lang.get("admin.help-restart"));
        MessageUtil.sendText(sender, Lang.get("admin.help-announcement"));
        MessageUtil.sendText(sender, Lang.get("admin.help-discord"));
        MessageUtil.sendText(sender, Lang.get("admin.help-feature"));
        MessageUtil.sendText(sender, Lang.get("admin.help-reload"));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("corthoncore.admin")) {
            return List.of();
        }
        if (args.length == 1) {
            return filter(List.of("admin"), args[0]);
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("admin")) {
            return filter(ACTIONS, args[1]);
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("admin")) {
            String action = args[1].toLowerCase(Locale.ROOT);
            if (action.equals("set") || action.equals("remove")) {
                return filter(TARGETS, args[2]);
            }
            if (action.equals("maintenance")) {
                return filter(List.of("on", "off", "whitelist"), args[2]);
            }
            if (action.equals("discord")) {
                return filter(List.of("test"), args[2]);
            }
            if (action.equals("restart")) {
                return filter(List.of("cancel"), args[2]);
            }
            if (action.equals("disable") || action.equals("enable")) {
                return filter(List.of("spawn", "hub", "selector"), args[2]);
            }
        }
        if (args.length == 4 && args[0].equalsIgnoreCase("admin")
                && args[1].equalsIgnoreCase("maintenance") && args[2].equalsIgnoreCase("whitelist")) {
            return filter(List.of("add", "remove", "list"), args[3]);
        }
        if (args.length == 4 && args[0].equalsIgnoreCase("admin") && args[1].equalsIgnoreCase("discord")
                && args[2].equalsIgnoreCase("test")) {
            return filter(List.of("server-status", "player-activity", "achievements", "announcements"), args[3]);
        }
        return List.of();
    }

    private List<String> filter(List<String> options, String input) {
        String lower = input.toLowerCase(Locale.ROOT);
        return options.stream()
                .filter(option -> option.startsWith(lower))
                .toList();
    }
}
