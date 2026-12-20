package com.corthon.core.database;

import com.corthon.core.model.PlayerWarp;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Access to the player_warps table. All methods are synchronized, so they are safe to call from async threads.
 */
public final class PlayerWarpDao {

    private final Database database;

    public PlayerWarpDao(Database database) {
        this.database = database;
    }

    /** Insert baru, atau update lokasi jika warp_key sudah ada (created_at dipertahankan). */
    public synchronized void upsert(PlayerWarp warp) throws SQLException {
        String sql = """
                INSERT INTO player_warps
                    (warp_key, display_name, owner_uuid, owner_name, world, x, y, z, yaw, pitch, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT(warp_key) DO UPDATE SET
                    display_name = excluded.display_name,
                    owner_name = excluded.owner_name,
                    world = excluded.world,
                    x = excluded.x,
                    y = excluded.y,
                    z = excluded.z,
                    yaw = excluded.yaw,
                    pitch = excluded.pitch
                """;
        try (PreparedStatement ps = database.connection().prepareStatement(sql)) {
            ps.setString(1, warp.warpKey());
            ps.setString(2, warp.displayName());
            ps.setString(3, warp.ownerUuid().toString());
            ps.setString(4, warp.ownerName());
            ps.setString(5, warp.world());
            ps.setDouble(6, warp.x());
            ps.setDouble(7, warp.y());
            ps.setDouble(8, warp.z());
            ps.setDouble(9, warp.yaw());
            ps.setDouble(10, warp.pitch());
            ps.setLong(11, warp.createdAt());
            ps.executeUpdate();
        }
    }

    public synchronized int countByOwner(UUID owner) throws SQLException {
        String sql = "SELECT COUNT(*) FROM player_warps WHERE owner_uuid = ?";
        try (PreparedStatement ps = database.connection().prepareStatement(sql)) {
            ps.setString(1, owner.toString());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    public synchronized int countAll() throws SQLException {
        String sql = "SELECT COUNT(*) FROM player_warps";
        try (PreparedStatement ps = database.connection().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public synchronized Optional<PlayerWarp> findByWarpKey(String warpKey) throws SQLException {
        String sql = "SELECT * FROM player_warps WHERE warp_key = ?";
        try (PreparedStatement ps = database.connection().prepareStatement(sql)) {
            ps.setString(1, warpKey);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        }
    }

    public synchronized List<PlayerWarp> findPage(int offset, int limit) throws SQLException {
        String sql = "SELECT * FROM player_warps ORDER BY id LIMIT ? OFFSET ?";
        List<PlayerWarp> result = new ArrayList<>();
        try (PreparedStatement ps = database.connection().prepareStatement(sql)) {
            ps.setInt(1, limit);
            ps.setInt(2, offset);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(mapRow(rs));
                }
            }
        }
        return result;
    }

    public synchronized boolean deleteByWarpKey(String warpKey) throws SQLException {
        String sql = "DELETE FROM player_warps WHERE warp_key = ?";
        try (PreparedStatement ps = database.connection().prepareStatement(sql)) {
            ps.setString(1, warpKey);
            return ps.executeUpdate() > 0;
        }
    }

    private PlayerWarp mapRow(ResultSet rs) throws SQLException {
        return new PlayerWarp(
                rs.getLong("id"),
                rs.getString("warp_key"),
                rs.getString("display_name"),
                UUID.fromString(rs.getString("owner_uuid")),
                rs.getString("owner_name"),
                rs.getString("world"),
                rs.getDouble("x"),
                rs.getDouble("y"),
                rs.getDouble("z"),
                (float) rs.getDouble("yaw"),
                (float) rs.getDouble("pitch"),
                rs.getLong("created_at")
        );
    }
}
