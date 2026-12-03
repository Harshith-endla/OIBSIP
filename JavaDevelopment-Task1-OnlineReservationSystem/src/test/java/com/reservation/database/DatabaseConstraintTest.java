
package com.reservation.database;

import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DatabaseConstraintTest {

    @Test
    void shouldRejectDuplicateUserEmail() throws Exception {

        try (Connection connection = createConnectionWithTestData()) {

            String sql = """
                    INSERT INTO Users
                        (full_name, email, phone, password_hash)
                    VALUES (?, ?, ?, ?)
                    """;

            try (PreparedStatement statement = connection.prepareStatement(sql)) {

                statement.setString(1, "Another User");
                statement.setString(2, "test@example.com");
                statement.setString(3, "9876543211");
                statement.setString(4, "another_hash");

                assertThrows(SQLException.class, statement::executeUpdate);
            }
        }
    }

    @Test
    void shouldRejectDuplicateTrainNumber() throws Exception {

        try (Connection connection = createConnectionWithTestData()) {

            String sql = """
                    INSERT INTO Trains
                        (train_number, train_name, source, destination)
                    VALUES (?, ?, ?, ?)
                    """;

            try (PreparedStatement statement = connection.prepareStatement(sql)) {

                statement.setString(1, "12701");
                statement.setString(2, "Another Express");
                statement.setString(3, "Hyderabad");
                statement.setString(4, "Bangalore");

                assertThrows(SQLException.class, statement::executeUpdate);
            }
        }
    }

    @Test
    void shouldRejectZeroTotalSeatsForScheduleClass() throws Exception {

        try (Connection connection = createConnectionWithTestData()) {
            assertInvalidScheduleClass(connection, "SL", 0, 0, 1000);
        }
    }

    @Test
    void shouldRejectNegativeAvailableSeatsForScheduleClass()
            throws Exception {

        try (Connection connection = createConnectionWithTestData()) {
            assertInvalidScheduleClass(connection, "3A", 100, -1, 2000);
        }
    }

    @Test
    void shouldRejectAvailableSeatsGreaterThanTotalSeats()
            throws Exception {

        try (Connection connection = createConnectionWithTestData()) {
            assertInvalidScheduleClass(connection, "2A", 100, 101, 3000);
        }
    }

    @Test
    void shouldRejectNegativeFareForScheduleClass() throws Exception {

        try (Connection connection = createConnectionWithTestData()) {
            assertInvalidScheduleClass(connection, "SL", 100, 100, -1);
        }
    }

    @Test
    void shouldRejectDuplicateClassForSameSchedule() throws Exception {

        try (Connection connection = createConnectionWithTestData()) {

            assertThrows(
                    SQLException.class,
                    () -> insertScheduleClass(
                            connection, 1, "SL", 50, 50, 1500));
        }
    }

    @Test
    void shouldRejectPassengerCountBelowOne() throws Exception {

        try (Connection connection = createConnectionWithTestData()) {
            assertInvalidReservation(connection, 0, 1000, "BOOKED");
        }
    }

    @Test
    void shouldRejectPassengerCountAboveSeven() throws Exception {

        try (Connection connection = createConnectionWithTestData()) {
            assertInvalidReservation(connection, 8, 8000, "BOOKED");
        }
    }

    @Test
    void shouldRejectNegativeTotalFare() throws Exception {

        try (Connection connection = createConnectionWithTestData()) {
            assertInvalidReservation(connection, 2, -1, "BOOKED");
        }
    }

    @Test
    void shouldRejectInvalidReservationStatus() throws Exception {

        try (Connection connection = createConnectionWithTestData()) {
            assertInvalidReservation(connection, 2, 2000, "PENDING");
        }
    }

    @Test
    void shouldRejectPassengerWithoutDateOfBirth() throws Exception {

        try (Connection connection = createConnectionWithTestData()) {

            createValidReservation(connection, 1);

            assertInvalidPassenger(
                    connection,
                    "Test Passenger",
                    null,
                    "MALE",
                    "S1");
        }
    }

    @Test
    void shouldRejectInvalidPassengerGender() throws Exception {

        try (Connection connection = createConnectionWithTestData()) {

            createValidReservation(connection, 1);

            assertInvalidPassenger(
                    connection,
                    "Test Passenger",
                    "2001-05-15",
                    "INVALID",
                    "S1");
        }
    }

    @Test
    void shouldRejectDuplicateSeatNumberWithinSameScheduleClass()
            throws Exception {

        try (Connection connection = createConnectionWithTestData()) {

            createValidReservation(connection, 2);

            insertPassenger(
                    connection,
                    "First Passenger",
                    "2001-05-15",
                    "MALE",
                    "S1",
                    1);

            assertThrows(
                    SQLException.class,
                    () -> insertPassenger(
                            connection,
                            "Second Passenger",
                            "1998-08-20",
                            "FEMALE",
                            "S1",
                            1));
        }
    }

    @Test
    void shouldAllowSameSeatNumberInDifferentScheduleClasses()
            throws Exception {

        try (Connection connection = createConnectionWithTestData()) {

            // Add another class to the same train schedule.
            insertScheduleClass(
                    connection, 1, "3A", 50, 50, 2500);

            // Create a reservation in the original class.
            createValidReservation(connection, 1);

            // Create another reservation in the second class.
            createReservation(connection, 2, 1, 2500);

            int firstPassengerRows = insertPassenger(
                    connection,
                    "Sleeper Passenger",
                    "2001-05-15",
                    "MALE",
                    "S1",
                    1);

            int secondPassengerRows = insertPassenger(
                    connection,
                    "AC Passenger",
                    "1998-08-20",
                    "FEMALE",
                    "S1",
                    2);

            assertEquals(1, firstPassengerRows);
            assertEquals(1, secondPassengerRows);
        }
    }

    @Test
    void shouldAcceptValidPassengerRecord() throws Exception {

        try (Connection connection = createConnectionWithTestData()) {

            createValidReservation(connection, 1);

            int rowsInserted = insertPassenger(
                    connection,
                    "Test Passenger",
                    "2001-05-15",
                    "MALE",
                    "S1",
                    1);

            assertEquals(1, rowsInserted);
        }
    }

    // Creates an in-memory database with a test user, train,
    // schedule, and one schedule class.
    private Connection createConnectionWithTestData()
            throws SQLException {

        Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:");

        try {

            try (Statement statement = connection.createStatement()) {
                statement.execute("PRAGMA foreign_keys = ON");
            }

            DatabaseSchema.createTables(connection);

            String userSql = """
                    INSERT INTO Users
                        (user_id, full_name, email, phone, password_hash)
                    VALUES
                        (1, 'Test User', 'test@example.com',
                         '9876543210', 'sample_hash')
                    """;

            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate(userSql);
            }

            String trainSql = """
                    INSERT INTO Trains
                        (train_id, train_number, train_name, source, destination)
                    VALUES
                        (1, '12701', 'Test Express', 'Hyderabad', 'Chennai')
                    """;

            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate(trainSql);
            }

            String scheduleSql = """
                    INSERT INTO Train_Schedules
                        (schedule_id, train_id, journey_date,
                         departure_time, arrival_time)
                    VALUES
                        (1, 1, '2026-11-30', '08:00', '12:00')
                    """;

            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate(scheduleSql);
            }

            insertScheduleClass(
                    connection, 1, "SL", 100, 100, 1000);

            return connection;

        } catch (SQLException exception) {

            connection.close();
            throw exception;
        }
    }

    // Inserts a schedule class with the supplied values.
    private void insertScheduleClass(
            Connection connection,
            int scheduleId,
            String classType,
            int totalSeats,
            int availableSeats,
            int farePerSeat) throws SQLException {

        String sql = """
                INSERT INTO Train_Schedule_Classes
                    (schedule_id, class_type, total_seats,
                     available_seats, fare_per_seat)
                VALUES (?, ?, ?, ?, ?)
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, scheduleId);
            statement.setString(2, classType);
            statement.setInt(3, totalSeats);
            statement.setInt(4, availableSeats);
            statement.setInt(5, farePerSeat);

            statement.executeUpdate();
        }
    }

    // Attempts to insert a schedule class with invalid values.
    private void assertInvalidScheduleClass(
            Connection connection,
            String classType,
            int totalSeats,
            int availableSeats,
            int farePerSeat) throws SQLException {

        assertThrows(
                SQLException.class,
                () -> insertScheduleClass(
                        connection,
                        1,
                        classType,
                        totalSeats,
                        availableSeats,
                        farePerSeat));
    }

    // Creates a reservation using the specified schedule class.
    private void createReservation(
            Connection connection,
            int scheduleClassId,
            int passengerCount,
            int totalFare) throws SQLException {

        String sql = """
                INSERT INTO Reservations
                    (pnr, user_id, schedule_id, schedule_class_id,
                     booking_date, passenger_count, total_fare, status)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, "PNR" + scheduleClassId + "12345");
            statement.setInt(2, 1);
            statement.setInt(3, 1);
            statement.setInt(4, scheduleClassId);
            statement.setString(5, "2026-11-19");
            statement.setInt(6, passengerCount);
            statement.setInt(7, totalFare);
            statement.setString(8, "BOOKED");

            statement.executeUpdate();
        }
    }

    // Attempts to insert a reservation with invalid values.
    private void assertInvalidReservation(
            Connection connection,
            int passengerCount,
            int totalFare,
            String status) throws SQLException {

        String sql = """
                INSERT INTO Reservations
                    (pnr, user_id, schedule_id, schedule_class_id,
                     booking_date, passenger_count, total_fare, status)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, "PNR123456");
            statement.setInt(2, 1);
            statement.setInt(3, 1);
            statement.setInt(4, 1);
            statement.setString(5, "2026-11-19");
            statement.setInt(6, passengerCount);
            statement.setInt(7, totalFare);
            statement.setString(8, status);

            assertThrows(SQLException.class, statement::executeUpdate);
        }
    }

    // Creates a valid reservation for passenger constraint tests.
    private void createValidReservation(
            Connection connection,
            int passengerCount) throws SQLException {

        createReservation(
                connection,
                1,
                passengerCount,
                passengerCount * 1000);
    }

    // Inserts a passenger and returns the number of inserted rows.
    private int insertPassenger(
            Connection connection,
            String passengerName,
            String dateOfBirth,
            String gender,
            String seatNumber,
            int scheduleClassId) throws SQLException {

        String sql = """
                INSERT INTO Reservation_Passengers
                    (reservation_id, schedule_class_id, passenger_name,
                     date_of_birth, gender, seat_number)
                VALUES (?, ?, ?, ?, ?, ?)
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, scheduleClassId);
            statement.setInt(2, scheduleClassId);
            statement.setString(3, passengerName);
            statement.setString(4, dateOfBirth);
            statement.setString(5, gender);
            statement.setString(6, seatNumber);

            return statement.executeUpdate();
        }
    }

    // Attempts to insert a passenger with invalid values.
    private void assertInvalidPassenger(
            Connection connection,
            String passengerName,
            String dateOfBirth,
            String gender,
            String seatNumber) {

        assertThrows(
                SQLException.class,
                () -> insertPassenger(
                        connection,
                        passengerName,
                        dateOfBirth,
                        gender,
                        seatNumber,
                        1));
    }
}
