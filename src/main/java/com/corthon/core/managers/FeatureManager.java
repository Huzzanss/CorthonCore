package com.corthon.core.managers;

import com.corthon.core.database.SettingsDao;

import java.sql.SQLException;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * Turns features on or off without a restart. The state is saved in the settings table.
 * Features:
 * - spawn: /spawn and sending players to spawn on join
 * - hub: /hub
 * - selector: the world and server buttons in the Hub menu
 */
public final class FeatureManager {

    public enum Feature {
        SPAWN,
        HUB,
        SELECTOR;

        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }

        public static Optional<Feature> fromKey(String key) {
            for (Feature feature : values()) {
                if (feature.key().equalsIgnoreCase(key)) {
                    return Optional.of(feature);
                }
            }
            return Optional.empty();
        }
    }

    private final SettingsDao settings;
    private final Set<Feature> disabled = EnumSet.noneOf(Feature.class);

    public FeatureManager(SettingsDao settings) {
        this.settings = settings;
    }

    public void load() throws SQLException {
        disabled.clear();
        for (Feature feature : Feature.values()) {
            if (settings.get(settingKey(feature)).map(Boolean::parseBoolean).orElse(false)) {
                disabled.add(feature);
            }
        }
    }

    public boolean isDisabled(Feature feature) {
        return disabled.contains(feature);
    }

    public void setDisabled(Feature feature, boolean value) throws SQLException {
        settings.put(settingKey(feature), String.valueOf(value));
        if (value) {
            disabled.add(feature);
        } else {
            disabled.remove(feature);
        }
    }

    private static String settingKey(Feature feature) {
        return "feature." + feature.key() + ".disabled";
    }
}
