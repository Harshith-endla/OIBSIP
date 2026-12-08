
package com.reservation.database;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

public class DatabaseConnection {

    private static final String DATABASE_URL = loadDatabaseUrl();

    private DatabaseConnection() {
        // Utility class.
    }

    private static String loadDatabaseUrl() {

        Properties properties = new Properties();

        // Load application.properties from the classpath.
        try (InputStream input = DatabaseConnection.class
                .getClassLoader()
                .getResourceAsStream("application.properties")) {

            if (input == null) {
                throw new IllegalStateException(
                        "application.properties file not found.");
            }

            properties.load(input);

            String databaseUrl = properties.getProperty("database.url");

            if (databaseUrl == null || databaseUrl.isBlank()) {
                throw new IllegalStateException(
                        "Database URL is missing in application.properties.");
            }

            return databaseUrl.trim();

        } catch (IOException e) {

            throw new IllegalStateException(
                    "Unable to load application.properties.", e);
        }
    }

    public static Connection getConnection() throws SQLException {

        Connection connection = DriverManager.getConnection(DATABASE_URL);

        try (Statement statement = connection.createStatement()) {

            // Enable foreign-key enforcement for every connection.
            statement.execute("PRAGMA foreign_keys = ON");

            // Verify that foreign-key enforcement is enabled.
            try (var result = statement.executeQuery(
                    "PRAGMA foreign_keys")) {

                if (!result.next() || result.getInt(1) != 1) {
                    throw new SQLException(
                            "Unable to enable SQLite foreign-key enforcement.");
                }
            }

            return connection;

        } catch (SQLException e) {

            connection.close();
            throw e;
        }
    }
}
