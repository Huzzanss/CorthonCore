package com.corthon.core.database;

import com.corthon.core.model.SavedLocation;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Access to the saved_locations table (spawn, hubs, and other admin-saved locations).
 */
public final class LocationDao {

    private final Database database;

    public LocationDao(Database database) {
        this.database = database;
    }

    public synchronized void upsert(SavedLocation location) throws SQLException {
        String sql = """
                INSERT INTO saved_locations (name, world, x, y, z, yaw, pitch)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT(name) DO UPDATE SET
                    world = excluded.world,
                    x = excluded.x,
                    y = excluded.y,
                    z = excluded.z,
                    yaw = excluded.yaw,
                    pitch = excluded.pitch
                """;
        try (PreparedStatement ps = database.connection().prepareStatement(sql)) {
            ps.setString(1, location.name());
            ps.setString(2, location.world());
            ps.setDouble(3, location.x());
            ps.setDouble(4, location.y());
            ps.setDouble(5, location.z());
            ps.setDouble(6, location.yaw());
            ps.setDouble(7, location.pitch());
            ps.executeUpdate();
        }
    }

    public synchronized boolean delete(String name) throws SQLException {
        String sql = "DELETE FROM saved_locations WHERE name = ?";
        try (PreparedStatement ps = database.connection().prepareStatement(sql)) {
            ps.setString(1, name);
            return ps.executeUpdate() > 0;
        }
    }

    public synchronized List<SavedLocation> findAll() throws SQLException {
        String sql = "SELECT * FROM saved_locations";
        List<SavedLocation> result = new ArrayList<>();
        try (PreparedStatement ps = database.connection().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(new SavedLocation(
                        rs.getString("name"),
                        rs.getString("world"),
                        rs.getDouble("x"),
                        rs.getDouble("y"),
                        rs.getDouble("z"),
                        (float) rs.getDouble("yaw"),
                        (float) rs.getDouble("pitch")
                ));
            }
        }
        return result;
    }
}
