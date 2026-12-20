package com.corthon.core.lang;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;

/**
 * Loads every player-facing message from lang.yml.
 * Keys missing from the server's file are copied from the default lang.yml bundled in the JAR.
 */
public final class Lang {

    private static JavaPlugin plugin;
    private static YamlConfiguration messages = new YamlConfiguration();
    private static final Set<String> warnedKeys = new HashSet<>();

    private Lang() {
    }

    public static void load(JavaPlugin owner) {
        plugin = owner;
        File file = new File(owner.getDataFolder(), "lang.yml");
        if (!file.exists()) {
            owner.saveResource("lang.yml", false);
        }
        YamlConfiguration user = YamlConfiguration.loadConfiguration(file);
        boolean changed = false;

        try (InputStream in = owner.getResource("lang.yml")) {
            if (in != null) {
                YamlConfiguration defaults = YamlConfiguration.loadConfiguration(
                        new InputStreamReader(in, StandardCharsets.UTF_8));
                for (String key : defaults.getKeys(true)) {
                    if (!defaults.isConfigurationSection(key) && !user.contains(key)) {
                        user.set(key, defaults.get(key));
                        changed = true;
                    }
                }
            }
        } catch (IOException e) {
            owner.getLogger().warning("Could not read the default lang.yml: " + e.getMessage());
        }

        if (changed) {
            try {
                user.save(file);
            } catch (IOException e) {
                owner.getLogger().warning("Could not save lang.yml: " + e.getMessage());
            }
        }
        messages = user;
        warnedKeys.clear();
    }

    /**
     * Returns the message for a key, with {name} placeholders replaced.
     * Usage: Lang.get("teleport.success", "target", "Spawn").
     */
    public static String get(String key, Object... placeholders) {
        String text = messages.getString(key);
        if (text == null) {
            if (plugin != null && warnedKeys.add(key)) {
                plugin.getLogger().warning("Missing language key: " + key);
            }
            text = key;
        }
        for (int i = 0; i + 1 < placeholders.length; i += 2) {
            text = text.replace("{" + placeholders[i] + "}", String.valueOf(placeholders[i + 1]));
        }
        return text;
    }
}
