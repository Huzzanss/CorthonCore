package com.corthon.core.managers;

import com.corthon.core.CorthonCore;
import com.corthon.core.model.HubItem;
import com.corthon.core.model.ServerWarp;
import com.corthon.core.utils.MapValues;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Reads every option from config.yml.
 */
public final class ConfigManager {

    public enum TeleportMode {
        MULTIVERSE,
        PROXY
    }

    /** Slots 36-44 are used by GUI navigation, so content is limited to 0-35. */
    private static final int MAX_CONTENT_SLOT = 35;
    private static final ZoneId DEFAULT_ZONE = ZoneId.of("Asia/Jakarta");

    private final CorthonCore plugin;

    private TeleportMode teleportMode = TeleportMode.MULTIVERSE;
    private int warmupSeconds = 3;
    private int defaultMaxPlayerWarps = 1;
    private long clickCooldownMs = 500L;
    private int progressFlushSeconds = 60;
    private ZoneId timeZone = DEFAULT_ZONE;
    private Set<String> blacklistedWorlds = Set.of();
    private boolean compassEnabled = true;
    private int compassSlot = 8;
    private List<HubItem> hubItems = List.of();
    private List<ServerWarp> serverWarps = List.of();

    public ConfigManager(CorthonCore plugin) {
        this.plugin = plugin;
    }

    public void load() {
        plugin.reloadConfig();
        FileConfiguration config = plugin.getConfig();

        teleportMode = parseMode(config.getString("teleport-mode", "MULTIVERSE"));
        warmupSeconds = Math.max(0, config.getInt("warmup-seconds", 3));
        defaultMaxPlayerWarps = Math.max(0, config.getInt("default-max-player-warps", 1));
        clickCooldownMs = Math.max(0L, config.getLong("click-cooldown-ms", 500L));
        progressFlushSeconds = Math.max(5, config.getInt("progress-flush-seconds", 60));
        timeZone = parseZone(config.getString("timezone", "Asia/Jakarta"));
        blacklistedWorlds = config.getStringList("blacklisted-worlds").stream()
                .map(name -> name.toLowerCase(Locale.ROOT))
                .collect(Collectors.toUnmodifiableSet());
        compassEnabled = config.getBoolean("hub-compass.enabled", true);
        compassSlot = Math.max(0, Math.min(8, config.getInt("hub-compass.slot", 8)));
        hubItems = parseHubItems(config.getMapList("hub-items"));
        serverWarps = parseServerWarps(config.getMapList("server-warps"));
    }

    private TeleportMode parseMode(String raw) {
        try {
            return TeleportMode.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            plugin.getLogger().warning("Invalid teleport-mode '" + raw + "', using MULTIVERSE");
            return TeleportMode.MULTIVERSE;
        }
    }

    private ZoneId parseZone(String raw) {
        try {
            return ZoneId.of(raw.trim());
        } catch (DateTimeException e) {
            plugin.getLogger().warning("Invalid timezone '" + raw + "', using Asia/Jakarta");
            return DEFAULT_ZONE;
        }
    }

    private List<HubItem> parseHubItems(List<Map<?, ?>> raw) {
        List<HubItem> items = new ArrayList<>();
        Set<Integer> usedSlots = new HashSet<>();
        for (Map<?, ?> entry : raw) {
            int slot = MapValues.intValue(entry, "slot", -1);
            if (slot < 0 || slot > MAX_CONTENT_SLOT) {
                plugin.getLogger().warning("hub-items: slot " + slot + " is outside 0-35, skipped");
                continue;
            }
            if (!usedSlots.add(slot)) {
                plugin.getLogger().warning("hub-items: slot " + slot + " is used more than once, skipped");
                continue;
            }
            items.add(new HubItem(
                    MapValues.str(entry, "name", "&fWorld"),
                    material(MapValues.str(entry, "icon", "STONE")),
                    slot,
                    MapValues.str(entry, "world", ""),
                    MapValues.str(entry, "server", ""),
                    MapValues.strList(entry, "lore")
            ));
        }
        return List.copyOf(items);
    }

    private List<ServerWarp> parseServerWarps(List<Map<?, ?>> raw) {
        List<ServerWarp> warps = new ArrayList<>();
        Set<Integer> usedSlots = new HashSet<>();
        for (Map<?, ?> entry : raw) {
            int slot = MapValues.intValue(entry, "slot", -1);
            if (slot < 0 || slot > MAX_CONTENT_SLOT) {
                plugin.getLogger().warning("server-warps: slot " + slot + " is outside 0-35, skipped");
                continue;
            }
            if (!usedSlots.add(slot)) {
                plugin.getLogger().warning("server-warps: slot " + slot + " is used more than once, skipped");
                continue;
            }
            warps.add(new ServerWarp(
                    MapValues.str(entry, "name", "&fWarp"),
                    material(MapValues.str(entry, "icon", "STONE")),
                    slot,
                    MapValues.str(entry, "world", "world"),
                    MapValues.doubleValue(entry, "x", 0.5),
                    MapValues.doubleValue(entry, "y", 64),
                    MapValues.doubleValue(entry, "z", 0.5),
                    (float) MapValues.doubleValue(entry, "yaw", 0),
                    (float) MapValues.doubleValue(entry, "pitch", 0),
                    MapValues.strList(entry, "lore")
            ));
        }
        return List.copyOf(warps);
    }

    private Material material(String name) {
        Material material = Material.matchMaterial(name);
        if (material == null || !material.isItem()) {
            plugin.getLogger().warning("Invalid material in config: " + name + " (using STONE)");
            return Material.STONE;
        }
        return material;
    }

    /** Today's date in the configured timezone. Used for daily resets. */
    public LocalDate today() {
        return LocalDate.now(timeZone);
    }

    public TeleportMode getTeleportMode() {
        return teleportMode;
    }

    public int getWarmupSeconds() {
        return warmupSeconds;
    }

    public int getDefaultMaxPlayerWarps() {
        return defaultMaxPlayerWarps;
    }

    public long getClickCooldownMs() {
        return clickCooldownMs;
    }

    public int getProgressFlushSeconds() {
        return progressFlushSeconds;
    }

    public ZoneId getTimeZone() {
        return timeZone;
    }

    public boolean isBlacklistedWorld(String worldName) {
        return blacklistedWorlds.contains(worldName.toLowerCase(Locale.ROOT));
    }

    public boolean isCompassEnabled() {
        return compassEnabled;
    }

    public int getCompassSlot() {
        return compassSlot;
    }

    public List<HubItem> getHubItems() {
        return hubItems;
    }

    public List<ServerWarp> getServerWarps() {
        return serverWarps;
    }
}
