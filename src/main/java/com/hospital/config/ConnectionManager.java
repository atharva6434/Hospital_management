package com.hospital.config;

import com.hospital.exception.DataAccessException;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Manages JDBC connections and explicit transaction boundaries.
 */
public class ConnectionManager {
    private final DatabaseConfig config;
    private volatile boolean driverLoaded = false;

    public ConnectionManager(DatabaseConfig config) {
        this.config = config;
    }

    public DatabaseConfig getConfig() {
        return config;
    }

    private void ensureDriverLoaded() {
        if (!driverLoaded) {
            synchronized (this) {
                if (!driverLoaded) {
                    try {
                        Class.forName(config.getDriverClassName());
                        driverLoaded = true;
                    } catch (ClassNotFoundException e) {
                        throw new DataAccessException(
                                "JDBC driver not found (" + config.getDriverClassName() + "). Ensure mysql-connector-j is on the classpath.", e);
                    }
                }
            }
        }
    }

    public Connection getConnection() {
        ensureDriverLoaded();
        try {
            return DriverManager.getConnection(config.getUrl(), config.getUsername(), config.getPassword());
        } catch (SQLException e) {
            throw new DataAccessException("Failed to connect to database at " + config.getUrl(), e);
        }
    }

    public Connection getServerConnection() {
        ensureDriverLoaded();
        try {
            return DriverManager.getConnection(config.getServerRootUrl(), config.getUsername(), config.getPassword());
        } catch (SQLException e) {
            throw new DataAccessException("Failed to connect to MySQL server at " + config.getServerRootUrl(), e);
        }
    }

    public boolean testConnection() {
        try (Connection conn = getConnection()) {
            return conn.isValid(3);
        } catch (Exception e) {
            return false;
        }
    }

    @FunctionalInterface
    public interface TransactionCallback<T> {
        T execute(Connection conn) throws SQLException;
    }

    public <T> T executeInTransaction(TransactionCallback<T> callback) {
        try (Connection conn = getConnection()) {
            boolean previousAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                T result = callback.execute(conn);
                conn.commit();
                return result;
            } catch (Exception ex) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackEx) {
                    ex.addSuppressed(rollbackEx);
                }
                if (ex instanceof RuntimeException runtimeEx) {
                    throw runtimeEx;
                }
                throw new DataAccessException("Transaction failed: " + ex.getMessage(), ex);
            } finally {
                try {
                    conn.setAutoCommit(previousAutoCommit);
                } catch (SQLException ignored) {
                    // Connection is closing
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to execute database transaction", e);
        }
    }
}
