package com.helpdesk.util;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/** Opens connections to MySQL using the settings in db.properties, which every member has on her own computer. */
public final class DatabaseConnection {

    private static final Path SETTINGS_FILE = Path.of("db.properties");

    private DatabaseConnection() {
        // Prevent creating objects from this utility class
    }

    /** Without this file the server runs, but saves nothing. */
    public static boolean isConfigured() {
        return Files.exists(SETTINGS_FILE);
    }

    /** A new connection every time, because threads must not share one. The caller closes it. */
    public static Connection getConnection() throws SQLException {
        Properties settings = new Properties();
        try (InputStream in = Files.newInputStream(SETTINGS_FILE)) {
            settings.load(in);
        } catch (IOException e) {
            throw new SQLException("Cannot read " + SETTINGS_FILE, e);
        }
        return DriverManager.getConnection(
                settings.getProperty("db.url"),
                settings.getProperty("db.user"),
                settings.getProperty("db.password")
        );
    }
}
