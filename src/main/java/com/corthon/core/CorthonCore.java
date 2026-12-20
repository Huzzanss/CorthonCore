package com.corthon.core;

import com.corthon.core.commands.AnnouncementCommand;
import com.corthon.core.commands.CorthonCoreCommand;
import com.corthon.core.commands.HubCommand;
import com.corthon.core.commands.MenuCommand;
import com.corthon.core.commands.PlayerWarpCommand;
import com.corthon.core.commands.SpawnCommand;
import com.corthon.core.commands.StatsCommand;
import com.corthon.core.commands.WarpsCommand;
import com.corthon.core.database.Database;
import com.corthon.core.database.LocationDao;
import com.corthon.core.database.PlayerWarpDao;
import com.corthon.core.database.ProgressDao;
import com.corthon.core.database.SettingsDao;
import com.corthon.core.database.WhitelistDao;
import com.corthon.core.discord.DiscordNotifier;
import com.corthon.core.lang.Lang;
import com.corthon.core.listeners.DiscordListener;
import com.corthon.core.listeners.GuiListener;
import com.corthon.core.listeners.MaintenanceListener;
import com.corthon.core.listeners.PlayerListener;
import com.corthon.core.managers.AnnouncementManager;
import com.corthon.core.managers.ConfigManager;
import com.corthon.core.managers.CooldownManager;
import com.corthon.core.managers.DiscordStatusManager;
import com.corthon.core.managers.FeatureManager;
import com.corthon.core.managers.LocationManager;
import com.corthon.core.managers.MaintenanceManager;
import com.corthon.core.managers.PlayerWarpManager;
import com.corthon.core.managers.ProgressTracker;
import com.corthon.core.managers.RewardManager;
import com.corthon.core.managers.ScheduleManager;
import com.corthon.core.managers.TeleportManager;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.sql.SQLException;

public final class CorthonCore extends JavaPlugin {

    private ConfigManager configManager;
    private CooldownManager cooldownManager;
    private TeleportManager teleportManager;
    private PlayerWarpManager playerWarpManager;
    private LocationManager locationManager;
    private ProgressTracker progressTracker;
    private RewardManager rewardManager;
    private AnnouncementManager announcementManager;
    private DiscordNotifier discordNotifier;
    private MaintenanceManager maintenanceManager;
    private FeatureManager featureManager;
    private ScheduleManager scheduleManager;
    private DiscordStatusManager discordStatusManager;
    private Database database;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        configManager = new ConfigManager(this);
        configManager.load();
        Lang.load(this);

        cooldownManager = new CooldownManager(configManager);
        teleportManager = new TeleportManager(this, configManager);

        // database.db is created automatically in the plugin data folder
        database = new Database(new File(getDataFolder(), "database.db"));
        try {
            database.open(getLogger());
        } catch (SQLException e) {
            getLogger().severe("Failed to open the SQLite database: " + e.getMessage());
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        SettingsDao settingsDao = new SettingsDao(database);
        playerWarpManager = new PlayerWarpManager(this, configManager, new PlayerWarpDao(database));

        locationManager = new LocationManager(new LocationDao(database));
        try {
            locationManager.load();
        } catch (SQLException e) {
            getLogger().warning("Failed to load saved locations (spawn/hub): " + e.getMessage());
        }

        featureManager = new FeatureManager(settingsDao);
        try {
            featureManager.load();
        } catch (SQLException e) {
            getLogger().warning("Failed to load feature settings: " + e.getMessage());
        }

        maintenanceManager = new MaintenanceManager(settingsDao, new WhitelistDao(database));
        try {
            maintenanceManager.load();
        } catch (SQLException e) {
            getLogger().warning("Failed to load maintenance settings: " + e.getMessage());
        }

        progressTracker = new ProgressTracker(this, new ProgressDao(database));
        rewardManager = new RewardManager(this);
        announcementManager = new AnnouncementManager(this);
        scheduleManager = new ScheduleManager(this);

        discordNotifier = new DiscordNotifier(this);
        discordNotifier.reload();
        discordStatusManager = new DiscordStatusManager(this, settingsDao);

        long flushTicks = configManager.getProgressFlushSeconds() * 20L;
        Bukkit.getScheduler().runTaskTimer(this, progressTracker::flushAll, flushTicks, flushTicks);

        // Playtime: every online player gets one more minute of playtime each minute
        Bukkit.getScheduler().runTaskTimer(this, () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                progressTracker.add(player.getUniqueId(), ProgressTracker.PLAYTIME, 60L);
            }
        }, 1200L, 1200L);

        scheduleManager.startTips();
        discordStatusManager.start();

        // Needed to send players to another server (PROXY mode)
        getServer().getMessenger().registerOutgoingPluginChannel(this, "BungeeCord");

        getServer().getPluginManager().registerEvents(new GuiListener(this), this);
        getServer().getPluginManager().registerEvents(new PlayerListener(this), this);
        getServer().getPluginManager().registerEvents(new DiscordListener(this), this);
        getServer().getPluginManager().registerEvents(new MaintenanceListener(this), this);

        registerCommand("hub", new HubCommand(this));
        registerCommand("menu", new MenuCommand(this));
        registerCommand("warps", new WarpsCommand(this));
        registerCommand("pwarp", new PlayerWarpCommand(this));
        registerCommand("spawn", new SpawnCommand(this));
        registerCommand("stats", new StatsCommand(this));
        registerCommand("announcement", new AnnouncementCommand(this));
        registerCommand("corthoncore", new CorthonCoreCommand(this));

        discordNotifier.event(DiscordNotifier.SERVER_START, DiscordNotifier.Channel.SERVER_STATUS,
                Lang.get("discord.server-started"));

        getLogger().info("CorthonCore enabled.");
    }

    @Override
    public void onDisable() {
        if (teleportManager != null) {
            teleportManager.cancelAll();
        }
        if (scheduleManager != null) {
            scheduleManager.cancelAll();
        }
        if (discordStatusManager != null) {
            discordStatusManager.stop();
        }
        if (discordNotifier != null) {
            // Queued last, so it is sent after every other message still waiting
            discordNotifier.event(DiscordNotifier.SERVER_STOP, DiscordNotifier.Channel.SERVER_STATUS,
                    Lang.get("discord.server-stopped"));
            discordNotifier.shutdown();
        }
        if (progressTracker != null) {
            progressTracker.shutdown();
        }
        if (database != null) {
            database.close();
        }
    }

    private void registerCommand(String name, CommandExecutor executor) {
        PluginCommand command = getCommand(name);
        if (command == null) {
            getLogger().warning("Command '" + name + "' is missing from plugin.yml");
            return;
        }
        command.setExecutor(executor);
        if (executor instanceof TabCompleter completer) {
            command.setTabCompleter(completer);
        }
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public CooldownManager getCooldownManager() {
        return cooldownManager;
    }

    public TeleportManager getTeleportManager() {
        return teleportManager;
    }

    public PlayerWarpManager getPlayerWarpManager() {
        return playerWarpManager;
    }

    public LocationManager getLocationManager() {
        return locationManager;
    }

    public ProgressTracker getProgressTracker() {
        return progressTracker;
    }

    public RewardManager getRewardManager() {
        return rewardManager;
    }

    public AnnouncementManager getAnnouncementManager() {
        return announcementManager;
    }

    public DiscordNotifier getDiscordNotifier() {
        return discordNotifier;
    }

    public MaintenanceManager getMaintenanceManager() {
        return maintenanceManager;
    }

    public ScheduleManager getScheduleManager() {
        return scheduleManager;
    }

    public FeatureManager getFeatureManager() {
        return featureManager;
    }

    public DiscordStatusManager getDiscordStatusManager() {
        return discordStatusManager;
    }
}
