package com.corthon.core.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Access to the player_progress table (per-player numeric stats).
 */
public final class ProgressDao {

    private final Database database;

    public ProgressDao(Database database) {
        this.database = database;
    }

    public synchronized Map<String, Long> load(UUID id) throws SQLException {
        String sql = "SELECT stat, value FROM player_progress WHERE uuid = ?";
        Map<String, Long> result = new HashMap<>();
        try (PreparedStatement ps = database.connection().prepareStatement(sql)) {
            ps.setString(1, id.toString());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.put(rs.getString("stat"), rs.getLong("value"));
                }
            }
        }
        return result;
    }

    /** Writes the given stats in one transaction. */
    public synchronized void save(UUID id, Map<String, Long> values) throws SQLException {
        String sql = """
                INSERT INTO player_progress (uuid, stat, value) VALUES (?, ?, ?)
                ON CONFLICT(uuid, stat) DO UPDATE SET value = excluded.value
                """;
        Connection connection = database.connection();
        boolean autoCommit = connection.getAutoCommit();
        connection.setAutoCommit(false);
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            for (Map.Entry<String, Long> entry : values.entrySet()) {
                ps.setString(1, id.toString());
                ps.setString(2, entry.getKey());
                ps.setLong(3, entry.getValue());
                ps.addBatch();
            }
            ps.executeBatch();
            connection.commit();
        } catch (SQLException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(autoCommit);
        }
    }
}
