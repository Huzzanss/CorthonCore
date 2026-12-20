package com.corthon.core.database;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.logging.Logger;

/**
 * Versioned schema migrations. Each migration runs once, in a transaction, and its version is stored
 * in schema_version. Add new migrations at the end of ALL; never change a migration that already shipped.
 */
public final class Migrations {

    private record Migration(int version, List<String> statements) {
    }

    private static final List<Migration> ALL = List.of(
            new Migration(1, List.of(
                    """
                    CREATE TABLE IF NOT EXISTS player_warps (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        warp_key TEXT NOT NULL UNIQUE,
                        display_name TEXT NOT NULL,
                        owner_uuid TEXT NOT NULL,
                        owner_name TEXT NOT NULL,
                        world TEXT NOT NULL,
                        x REAL NOT NULL,
                        y REAL NOT NULL,
                        z REAL NOT NULL,
                        yaw REAL NOT NULL,
                        pitch REAL NOT NULL,
                        created_at INTEGER NOT NULL
                    )
                    """,
                    "CREATE INDEX IF NOT EXISTS idx_player_warps_owner ON player_warps(owner_uuid)",
                    "CREATE INDEX IF NOT EXISTS idx_player_warps_world ON player_warps(world)",
                    """
                    CREATE TABLE IF NOT EXISTS saved_locations (
                        name TEXT PRIMARY KEY,
                        world TEXT NOT NULL,
                        x REAL NOT NULL,
                        y REAL NOT NULL,
                        z REAL NOT NULL,
                        yaw REAL NOT NULL,
                        pitch REAL NOT NULL
                    )
                    """
            )),
            new Migration(2, List.of(
                    """
                    CREATE TABLE IF NOT EXISTS player_progress (
                        uuid TEXT NOT NULL,
                        stat TEXT NOT NULL,
                        value INTEGER NOT NULL,
                        PRIMARY KEY (uuid, stat)
                    )
                    """
            )),
            new Migration(3, List.of(
                    """
                    CREATE TABLE IF NOT EXISTS settings (
                        setting_key TEXT PRIMARY KEY,
                        setting_value TEXT NOT NULL
                    )
                    """,
                    """
                    CREATE TABLE IF NOT EXISTS maintenance_whitelist (
                        uuid TEXT PRIMARY KEY,
                        name TEXT NOT NULL
                    )
                    """
            ))
    );

    private Migrations() {
    }

    public static void migrate(Connection connection, Logger logger) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute("CREATE TABLE IF NOT EXISTS schema_version ("
                    + "id INTEGER PRIMARY KEY CHECK (id = 1), version INTEGER NOT NULL)");
        }

        int current = currentVersion(connection);
        for (Migration migration : ALL) {
            if (migration.version() <= current) {
                continue;
            }
            boolean autoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try (Statement statement = connection.createStatement()) {
                for (String sql : migration.statements()) {
                    statement.execute(sql);
                }
                statement.execute("INSERT INTO schema_version (id, version) VALUES (1, "
                        + migration.version() + ") ON CONFLICT(id) DO UPDATE SET version = "
                        + migration.version());
                connection.commit();
                logger.info("Applied database migration " + migration.version());
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(autoCommit);
            }
            current = migration.version();
        }
    }

    private static int currentVersion(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery("SELECT version FROM schema_version WHERE id = 1")) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }
}
