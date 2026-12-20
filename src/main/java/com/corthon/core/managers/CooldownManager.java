package com.corthon.core.managers;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Anti-spam for GUI clicks: a player can only press a button once per cooldown period.
 */
public final class CooldownManager {

    private final ConfigManager config;
    private final Map<UUID, Long> lastUse = new HashMap<>();

    public CooldownManager(ConfigManager config) {
        this.config = config;
    }

    /** @return true if the action is allowed and the cooldown has passed. */
    public boolean tryUse(UUID playerId) {
        long now = System.currentTimeMillis();
        Long last = lastUse.get(playerId);
        if (last != null && now - last < config.getClickCooldownMs()) {
            return false;
        }
        lastUse.put(playerId, now);
        return true;
    }

    public void remove(UUID playerId) {
        lastUse.remove(playerId);
    }
}
