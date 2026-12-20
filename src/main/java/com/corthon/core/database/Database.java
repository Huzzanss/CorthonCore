package com.corthon.core.database;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.logging.Logger;

/**
 * SQLite connection. Creates database.db on first start and runs pending migrations.
 */
public final class Database {

    private final File file;
    private Connection connection;

    public Database(File file) {
        this.file = file;
    }

    public synchronized void open(Logger logger) throws SQLException {
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            throw new SQLException("sqlite-jdbc driver not found", e);
        }

        file.getParentFile().mkdirs();
        connection = DriverManager.getConnection("jdbc:sqlite:" + file.getAbsolutePath());
        Migrations.migrate(connection, logger);
    }

    public synchronized Connection connection() {
        if (connection == null) {
            throw new IllegalStateException("Database is not open");
        }
        return connection;
    }

    public synchronized void close() {
        if (connection == null) {
            return;
        }
        try {
            connection.close();
        } catch (SQLException ignored) {
            // ignored during shutdown
        } finally {
            connection = null;
        }
    }
}
