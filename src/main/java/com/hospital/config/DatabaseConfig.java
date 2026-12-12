package com.hospital.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Loads JDBC database configuration from config/db.properties, classpath, and environment overrides.
 */
public class DatabaseConfig {
    private static final String DEFAULT_URL =
            "jdbc:mysql://localhost:3306/hospital_mgmt?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    private static final String DEFAULT_USER = "root";
    private static final String DEFAULT_PASSWORD = "";
    private static final String DEFAULT_DRIVER = "com.mysql.cj.jdbc.Driver";

    private final String url;
    private final String username;
    private final String password;
    private final String driverClassName;

    public DatabaseConfig(String url, String username, String password, String driverClassName) {
        this.url = url;
        this.username = username;
        this.password = password;
        this.driverClassName = driverClassName;
    }

    public static DatabaseConfig load() {
        Properties props = new Properties();
        Path externalConfig = Path.of("config", "db.properties");
        if (Files.exists(externalConfig)) {
            try (InputStream in = Files.newInputStream(externalConfig)) {
                props.load(in);
            } catch (IOException ignored) {
                // Fall back to defaults / environment variables
            }
        } else {
            try (InputStream in = DatabaseConfig.class.getClassLoader().getResourceAsStream("db.properties")) {
                if (in != null) {
                    props.load(in);
                }
            } catch (IOException ignored) {
                // Fall back to defaults / environment variables
            }
        }

        String url = resolve("HMS_DB_URL", props.getProperty("db.url"), DEFAULT_URL);
        String user = resolve("HMS_DB_USER", props.getProperty("db.username"), DEFAULT_USER);
        String password = resolve("HMS_DB_PASSWORD", props.getProperty("db.password"), DEFAULT_PASSWORD);
        String driver = resolve("HMS_DB_DRIVER", props.getProperty("db.driver"), DEFAULT_DRIVER);

        return new DatabaseConfig(url, user, password, driver);
    }

    private static String resolve(String envKey, String propValue, String fallback) {
        String envVal = System.getenv(envKey);
        if (envVal != null && !envVal.isEmpty()) {
            return envVal;
        }
        return propValue != null ? propValue : fallback;
    }

    public String getUrl() {
        return url;
    }

    /**
     * Returns a JDBC URL pointing at the MySQL server without requiring the database to exist yet.
     */
    public String getServerRootUrl() {
        int queryIdx = url.indexOf('?');
        String base = queryIdx >= 0 ? url.substring(0, queryIdx) : url;
        String query = queryIdx >= 0 ? url.substring(queryIdx) : "";
        int lastSlash = base.lastIndexOf('/');
        if (lastSlash > "jdbc:mysql://".length()) {
            return base.substring(0, lastSlash + 1) + query;
        }
        return url;
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }

    public String getDriverClassName() {
        return driverClassName;
    }
}
