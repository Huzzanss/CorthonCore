package com.corthon.core.database;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Maintenance whitelist, stored in the maintenance_whitelist table.
 */
public final class WhitelistDao {

    private final Database database;

    public WhitelistDao(Database database) {
        this.database = database;
    }

    public synchronized void add(UUID uuid, String name) throws SQLException {
        String sql = """
                INSERT INTO maintenance_whitelist (uuid, name) VALUES (?, ?)
                ON CONFLICT(uuid) DO UPDATE SET name = excluded.name
                """;
        try (PreparedStatement ps = database.connection().prepareStatement(sql)) {
            ps.setString(1, uuid.toString());
            ps.setString(2, name);
            ps.executeUpdate();
        }
    }

    public synchronized boolean remove(UUID uuid) throws SQLException {
        String sql = "DELETE FROM maintenance_whitelist WHERE uuid = ?";
        try (PreparedStatement ps = database.connection().prepareStatement(sql)) {
            ps.setString(1, uuid.toString());
            return ps.executeUpdate() > 0;
        }
    }

    public synchronized Map<UUID, String> findAll() throws SQLException {
        String sql = "SELECT uuid, name FROM maintenance_whitelist";
        Map<UUID, String> result = new HashMap<>();
        try (PreparedStatement ps = database.connection().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.put(UUID.fromString(rs.getString("uuid")), rs.getString("name"));
            }
        }
        return result;
    }
}
