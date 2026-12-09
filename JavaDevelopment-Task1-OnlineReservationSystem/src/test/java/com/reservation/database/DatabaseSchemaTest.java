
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
    void shouldCreateAllElevenTables() throws Exception {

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
                    "Train_Classes",
                    "Train_Class_Seats",
                    "Stations",
                    "Train_Route_Stations",
                    "Train_Schedules",
                    "Schedule_Stops",
                    "Reservations",
                    "Reservation_Passengers",
                    "Reservation_Seat_Allocations");

            assertEquals(expectedTables, actualTables);
        }
    }

    @Test
    void shouldCreateTrainClassesTableWithRequiredColumns()
            throws Exception {

        try (Connection connection = createConnection()) {

            DatabaseSchema.createTables(connection);

            Set<String> actualColumns = getColumns(connection, "Train_Classes");

            assertTrue(actualColumns.contains("train_class_id"));
            assertTrue(actualColumns.contains("train_id"));
            assertTrue(actualColumns.contains("class_type"));
            assertTrue(actualColumns.contains("total_seats"));
            assertTrue(actualColumns.contains("fare_per_km_paise"));

            assertEquals(5, actualColumns.size());
        }
    }

    @Test
    void shouldCreateTrainClassSeatsTableWithRequiredColumns()
            throws Exception {

        try (Connection connection = createConnection()) {

            DatabaseSchema.createTables(connection);

            Set<String> actualColumns = getColumns(
                    connection, "Train_Class_Seats");

            assertTrue(actualColumns.contains("train_class_seat_id"));
            assertTrue(actualColumns.contains("train_class_id"));
            assertTrue(actualColumns.contains("seat_number"));

            assertEquals(3, actualColumns.size());
        }
    }

    @Test
    void shouldCreateReservationsTableWithRequiredColumns()
            throws Exception {

        try (Connection connection = createConnection()) {

            DatabaseSchema.createTables(connection);

            Set<String> actualColumns = getColumns(connection, "Reservations");

            Set<String> expectedColumns = Set.of(
                    "reservation_id",
                    "pnr",
                    "user_id",
                    "schedule_id",
                    "train_class_id",
                    "boarding_station_id",
                    "destination_station_id",
                    "booking_date",
                    "passenger_count",
                    "distance_km",
                    "total_fare_paise",
                    "status");

            assertEquals(expectedColumns, actualColumns);
        }
    }

    @Test
    void shouldCreatePassengerTableWithDateOfBirth()
            throws Exception {

        try (Connection connection = createConnection()) {

            DatabaseSchema.createTables(connection);

            Set<String> actualColumns = getColumns(
                    connection, "Reservation_Passengers");

            assertTrue(actualColumns.contains("passenger_id"));
            assertTrue(actualColumns.contains("reservation_id"));
            assertTrue(actualColumns.contains("passenger_name"));
            assertTrue(actualColumns.contains("date_of_birth"));
            assertTrue(actualColumns.contains("gender"));

            assertFalse(actualColumns.contains("age"));
            assertFalse(actualColumns.contains("schedule_id"));
            assertFalse(actualColumns.contains("schedule_class_id"));

            assertEquals(5, actualColumns.size());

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
