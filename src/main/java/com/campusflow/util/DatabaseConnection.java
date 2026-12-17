package com.campusflow.util;

import com.campusflow.exception.DataAccessException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Manages JDBC connections to MySQL using environment variables or a local git-ignored
 * {@code db.properties} file. Never falls back to hardcoded credentials.
 */
public class DatabaseConnection {

    public static final String ENV_DB_URL = "CAMPUSFLOW_DB_URL";
    public static final String ENV_DB_USER = "CAMPUSFLOW_DB_USER";
    public static final String ENV_DB_PASSWORD = "CAMPUSFLOW_DB_PASSWORD";
    public static final String ENV_DB_CONFIG_PATH = "CAMPUSFLOW_DB_CONFIG";
    public static final String DEFAULT_CONFIG_FILE = "db.properties";

    private final String url;
    private final String username;
    private final String password;

    /**
     * Loads connection settings from environment variables, falling back to {@code db.properties}.
     */
    public DatabaseConnection() {
        Properties fileProps = loadPropertiesFile();
        this.url = firstNonBlank(System.getenv(ENV_DB_URL), fileProps.getProperty("db.url"));
        this.username = firstNonBlank(System.getenv(ENV_DB_USER), fileProps.getProperty("db.user"));
        this.password = firstNonNull(System.getenv(ENV_DB_PASSWORD), fileProps.getProperty("db.password"));
    }

    /**
     * Creates a connection factory with explicit JDBC parameters (e.g., for test databases).
     */
    public DatabaseConnection(String url, String username, String password) {
        this.url = url;
        this.username = username;
        this.password = password;
    }

    /**
     * Returns true if URL, username, and password are all configured.
     */
    public boolean isConfigured() {
        return url != null && !url.isBlank()
                && username != null && !username.isBlank()
                && password != null;
    }

    /**
     * Opens a new JDBC connection to the configured MySQL database.
     */
    public Connection getConnection() throws SQLException {
        if (!isConfigured()) {
            throw new DataAccessException(
                    "Database credentials are not configured. Set " + ENV_DB_URL + ", "
                            + ENV_DB_USER + ", and " + ENV_DB_PASSWORD
                            + " or create a local " + DEFAULT_CONFIG_FILE + " file.");
        }
        return DriverManager.getConnection(url, username, password);
    }

    /**
     * Checks whether a live connection can be established and validated.
     */
    public boolean testConnection() {
        if (!isConfigured()) {
            return false;
        }
        try (Connection connection = getConnection()) {
            return connection.isValid(2);
        } catch (SQLException ex) {
            return false;
        }
    }

    public String getUrl() {
        return url;
    }

    public String getUsername() {
        return username;
    }

    private Properties loadPropertiesFile() {
        Properties properties = new Properties();
        String customPath = firstNonBlank(
                System.getProperty("campusflow.db.config"),
                System.getenv(ENV_DB_CONFIG_PATH)
        );
        Path configPath = Path.of(customPath != null ? customPath : DEFAULT_CONFIG_FILE);
        if (Files.isRegularFile(configPath)) {
            try (InputStream in = Files.newInputStream(configPath)) {
                properties.load(in);
            } catch (IOException ex) {
                throw new DataAccessException("Failed to read database configuration file: " + configPath, ex);
            }
        }
        return properties;
    }

    private static String firstNonBlank(String primary, String fallback) {
        if (primary != null && !primary.isBlank()) {
            return primary.trim();
        }
        if (fallback != null && !fallback.isBlank()) {
            return fallback.trim();
        }
        return null;
    }

    private static String firstNonNull(String primary, String fallback) {
        return primary != null ? primary : fallback;
    }
}
