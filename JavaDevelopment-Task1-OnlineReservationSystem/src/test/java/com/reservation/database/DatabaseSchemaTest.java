
package com.reservation.database;

import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DatabaseSchemaTest {

    @Test
    void shouldCreateAllSixTables() throws Exception {

        try (Connection connection = createConnection()) {

            DatabaseSchema.createTables(connection);

            Set<String> actualTables = new HashSet<>();

            try (Statement statement = connection.createStatement();
                    ResultSet resultSet = statement.executeQuery("""
                            SELECT name
                            FROM sqlite_master
                            WHERE type = 'table'
                            AND name NOT LIKE 'sqlite_%'
                            """)) {

                while (resultSet.next()) {
                    actualTables.add(resultSet.getString("name"));
                }
            }

            Set<String> expectedTables = Set.of(
                    "Users",
                    "Trains",
                    "Train_Schedules",
                    "Train_Schedule_Classes",
                    "Reservations",
                    "Reservation_Passengers");

            assertEquals(expectedTables, actualTables);
        }
    }

    @Test
    void shouldCreateScheduleClassesTableWithRequiredColumns()
            throws Exception {

        try (Connection connection = createConnection()) {

            DatabaseSchema.createTables(connection);

            Set<String> actualColumns = getColumns(connection, "Train_Schedule_Classes");

            assertTrue(actualColumns.contains("schedule_class_id"));
            assertTrue(actualColumns.contains("schedule_id"));
            assertTrue(actualColumns.contains("class_type"));
            assertTrue(actualColumns.contains("total_seats"));
            assertTrue(actualColumns.contains("available_seats"));
            assertTrue(actualColumns.contains("fare_per_seat"));

            assertEquals(6, actualColumns.size());
        }
    }

    @Test
    void shouldCreateReservationsTableWithScheduleClassReference()
            throws Exception {

        try (Connection connection = createConnection()) {

            DatabaseSchema.createTables(connection);

            Set<String> actualColumns = getColumns(connection, "Reservations");

            assertTrue(actualColumns.contains("reservation_id"));
            assertTrue(actualColumns.contains("pnr"));
            assertTrue(actualColumns.contains("user_id"));
            assertTrue(actualColumns.contains("schedule_class_id"));
            assertTrue(actualColumns.contains("booking_date"));
            assertTrue(actualColumns.contains("passenger_count"));
            assertTrue(actualColumns.contains("total_fare"));
            assertTrue(actualColumns.contains("status"));

            // Schedule ID is derived through Train_Schedule_Classes.
            assertFalse(actualColumns.contains("schedule_id"));

            assertEquals(8, actualColumns.size());
        }
    }

    @Test
    void shouldCreatePassengerTableWithDateOfBirthAndScheduleClass()
            throws Exception {

        try (Connection connection = createConnection()) {

            DatabaseSchema.createTables(connection);

            Set<String> actualColumns = getColumns(connection, "Reservation_Passengers");

            assertTrue(actualColumns.contains("date_of_birth"));
            assertFalse(actualColumns.contains("age"));

            assertTrue(actualColumns.contains("passenger_id"));
            assertTrue(actualColumns.contains("reservation_id"));
            assertTrue(actualColumns.contains("schedule_class_id"));
            assertTrue(actualColumns.contains("passenger_name"));
            assertTrue(actualColumns.contains("gender"));
            assertTrue(actualColumns.contains("seat_number"));

            assertFalse(actualColumns.contains("schedule_id"));

            assertEquals(7, actualColumns.size());

            // Verify that foreign-key enforcement is enabled.
            try (Statement statement = connection.createStatement();
                    ResultSet resultSet = statement.executeQuery(
                            "PRAGMA foreign_keys")) {

                assertTrue(resultSet.next());
                assertEquals(1, resultSet.getInt(1));
            }

            // Verify that no foreign-key violations exist.
            try (Statement statement = connection.createStatement();
                    ResultSet resultSet = statement.executeQuery(
                            "PRAGMA foreign_key_check")) {

                assertFalse(resultSet.next());
            }
        }
    }

    @Test
    void shouldCreateUsersTableWithDefaultUserRole() throws Exception {

        try (Connection connection = createConnection()) {

            DatabaseSchema.createTables(connection);

            Set<String> actualColumns = getColumns(connection, "Users");

            assertTrue(actualColumns.contains("role"));

            // Insert a user without explicitly providing a role.
            try (Statement statement = connection.createStatement()) {

                statement.execute("""
                        INSERT INTO Users (
                            full_name,
                            email,
                            phone,
                            password_hash
                        )
                        VALUES (
                            'Test User',
                            'test@example.com',
                            '9876543210',
                            'test-password-hash'
                        )
                        """);
            }

            // Verify that the default role is USER.
            try (Statement statement = connection.createStatement();
                    ResultSet resultSet = statement.executeQuery("""
                            SELECT user_id, full_name, email, role
                            FROM Users
                            WHERE email = 'test@example.com'
                            """)) {

                assertTrue(resultSet.next());

                assertEquals(1, resultSet.getInt("user_id"));
                assertEquals("Test User", resultSet.getString("full_name"));
                assertEquals("test@example.com", resultSet.getString("email"));
                assertEquals("USER", resultSet.getString("role"));

                assertFalse(resultSet.next());
            }

            // Verify that running schema initialization again is safe.
            DatabaseSchema.createTables(connection);

            try (Statement statement = connection.createStatement();
                    ResultSet resultSet = statement.executeQuery("""
                            SELECT COUNT(*)
                            FROM Users
                            WHERE email = 'test@example.com'
                            AND role = 'USER'
                            """)) {

                assertTrue(resultSet.next());
                assertEquals(1, resultSet.getInt(1));
            }
        }
    }

    private Connection createConnection() throws Exception {

        Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:");

        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
        }

        return connection;
    }

    private Set<String> getColumns(
            Connection connection,
            String tableName) throws Exception {

        Set<String> columns = new HashSet<>();

        try (Statement statement = connection.createStatement();
                ResultSet resultSet = statement.executeQuery(
                        "PRAGMA table_info(" + tableName + ")")) {

            while (resultSet.next()) {
                columns.add(resultSet.getString("name"));
            }
        }

        return columns;
    }
}
