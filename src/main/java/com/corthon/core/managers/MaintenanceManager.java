package com.corthon.core.managers;

import com.corthon.core.database.SettingsDao;
import com.corthon.core.database.WhitelistDao;

import java.sql.SQLException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Maintenance mode. While it is on, only whitelisted players can join.
 * The state and the whitelist are saved in the database, so they survive a restart.
 */
public final class MaintenanceManager {

    static final String ENABLED_KEY = "maintenance.enabled";

    private final SettingsDao settings;
    private final WhitelistDao whitelistDao;
    private final Map<UUID, String> whitelist = new ConcurrentHashMap<>();
    private volatile boolean enabled;

    public MaintenanceManager(SettingsDao settings, WhitelistDao whitelistDao) {
        this.settings = settings;
        this.whitelistDao = whitelistDao;
    }

    public void load() throws SQLException {
        enabled = settings.get(ENABLED_KEY).map(Boolean::parseBoolean).orElse(false);
        whitelist.clear();
        whitelist.putAll(whitelistDao.findAll());
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean value) throws SQLException {
        settings.put(ENABLED_KEY, String.valueOf(value));
        enabled = value;
    }

    public boolean isWhitelisted(UUID id) {
        return whitelist.containsKey(id);
    }

    public void whitelistAdd(UUID id, String name) throws SQLException {
        whitelistDao.add(id, name);
        whitelist.put(id, name);
    }

    /** @return true if the player was on the whitelist and was removed. */
    public boolean whitelistRemove(UUID id) throws SQLException {
        boolean removed = whitelistDao.remove(id);
        whitelist.remove(id);
        return removed;
    }

    public Map<UUID, String> whitelistEntries() {
        return Map.copyOf(whitelist);
    }
}
