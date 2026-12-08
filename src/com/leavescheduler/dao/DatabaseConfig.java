package com.leavescheduler.dao;

import java.io.FileInputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Loads MySQL JDBC configuration from db.properties and creates Connections.
 */
public class DatabaseConfig {
    private static final String DEFAULT_URL =
            "jdbc:mysql://localhost:3306/leavescheduler?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";

    private final boolean enabled;
    private final String url;
    private final String user;
    private final String password;

    public DatabaseConfig() {
        Properties props = new Properties();
        try (FileInputStream fis = new FileInputStream("db.properties")) {
            props.load(fis);
        } catch (IOException ignored) {
            // Fall back to defaults if db.properties is absent
        }
        this.enabled = Boolean.parseBoolean(props.getProperty("db.enabled", "true").trim());
        this.url = props.getProperty("db.url", DEFAULT_URL).trim();
        this.user = props.getProperty("db.user", "root").trim();
        this.password = props.getProperty("db.password", "");
    }

    public boolean isEnabled() {
        return enabled;
    }

    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    public boolean testConnection() {
        if (!enabled) {
            return false;
        }
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            try (Connection conn = getConnection()) {
                return conn != null && !conn.isClosed();
            }
        } catch (ClassNotFoundException | SQLException e) {
            System.out.println("[DB-INFO] MySQL unavailable (" + e.getMessage() + "). Running in in-memory mode.");
            return false;
        }
    }
}
