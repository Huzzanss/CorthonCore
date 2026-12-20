package com.corthon.core.managers;

import com.corthon.core.database.LocationDao;
import com.corthon.core.model.SavedLocation;
import org.bukkit.Location;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Stores admin-set locations:
 * - spawn: one global point where every player enters on join.
 * - hub: one point per world, stored under the key "hub:&lt;world name&gt;".
 * Reads come from memory, and every change is written to the database.
 */
public final class LocationManager {

    public static final String SPAWN = "spawn";
    private static final String HUB_PREFIX = "hub:";

    private final LocationDao dao;
    private final Map<String, SavedLocation> cache = new HashMap<>();

    public LocationManager(LocationDao dao) {
        this.dao = dao;
    }

    public static String hubKey(String worldName) {
        return HUB_PREFIX + worldName;
    }

    public void load() throws SQLException {
        cache.clear();
        for (SavedLocation location : dao.findAll()) {
            cache.put(location.name(), location);
        }
    }

    public void set(String key, Location location) throws SQLException {
        SavedLocation saved = SavedLocation.of(key, location);
        dao.upsert(saved);
        cache.put(key, saved);
    }

    /** @return true if the location existed and was removed. */
    public boolean remove(String key) throws SQLException {
        dao.delete(key);
        return cache.remove(key) != null;
    }

    public Optional<SavedLocation> find(String key) {
        return Optional.ofNullable(cache.get(key));
    }

    /** @return a usable location, or empty if it is not set or its world is not loaded. */
    public Optional<Location> get(String key) {
        return find(key).map(SavedLocation::toLocation);
    }

    public Optional<Location> getSpawn() {
        return get(SPAWN);
    }

    public Optional<Location> getHub(String worldName) {
        return get(hubKey(worldName));
    }

    public Optional<SavedLocation> findHub(String worldName) {
        return find(hubKey(worldName));
    }

    /** @return every hub that has been set, sorted by world name. */
    public List<SavedLocation> findAllHubs() {
        return cache.values().stream()
                .filter(loc -> loc.name().startsWith(HUB_PREFIX))
                .sorted((a, b) -> a.world().compareToIgnoreCase(b.world()))
                .toList();
    }
}
