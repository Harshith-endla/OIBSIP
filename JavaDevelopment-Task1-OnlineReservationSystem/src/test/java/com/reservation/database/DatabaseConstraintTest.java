
package com.reservation.database;

import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DatabaseConstraintTest {

    @Test
    void shouldRejectDuplicateUserEmail() throws Exception {

        try (Connection connection = createConnectionWithTestData(true)) {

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

        try (Connection connection = createConnectionWithTestData(true)) {

            String sql = """
                    INSERT INTO Trains (train_number, train_name)
                    VALUES (?, ?)
                    """;

            try (PreparedStatement statement = connection.prepareStatement(sql)) {

                statement.setString(1, "12701");
                statement.setString(2, "Another Express");

                assertThrows(SQLException.class, statement::executeUpdate);
            }
        }
    }

    @Test
    void shouldRejectUnsupportedTrainClassType() throws Exception {

        try (Connection connection = createConnectionWithTestData(false)) {

            assertInvalidTrainClass(
                    connection, "INVALID", 10, 1000);
        }
    }

    @Test
    void shouldRejectZeroTotalSeatsForTrainClass() throws Exception {

        try (Connection connection = createConnectionWithTestData(false)) {

            assertInvalidTrainClass(
                    connection, "1A", 0, 1000);
        }
    }

    @Test
    void shouldRejectNegativeFarePerKilometre() throws Exception {

        try (Connection connection = createConnectionWithTestData(false)) {

            assertInvalidTrainClass(
                    connection, "2A", 10, -1);
        }
    }

    @Test
    void shouldRejectDuplicateClassForSameTrain() throws Exception {

        try (Connection connection = createConnectionWithTestData(false)) {

            assertThrows(
                    SQLException.class,
                    () -> insertTrainClass(
                            connection, "SL", 10, 1000));
        }
    }

    @Test
    void shouldRejectPassengerCountBelowOne() throws Exception {

        try (Connection connection = createConnectionWithTestData(true)) {

            assertInvalidReservation(connection, 0, 100000, "BOOKED");
        }
    }

    @Test
    void shouldRejectPassengerCountAboveSeven() throws Exception {

        try (Connection connection = createConnectionWithTestData(true)) {

            assertInvalidReservation(connection, 8, 800000, "BOOKED");
        }
    }

    @Test
    void shouldRejectNegativeTotalFare() throws Exception {

        try (Connection connection = createConnectionWithTestData(true)) {

            assertInvalidReservation(connection, 2, -1, "BOOKED");
        }
    }

    @Test
    void shouldRejectInvalidReservationStatus() throws Exception {

        try (Connection connection = createConnectionWithTestData(true)) {

            assertInvalidReservation(connection, 2, 200000, "PENDING");
        }
    }

    @Test
    void shouldRejectPassengerWithoutDateOfBirth() throws Exception {

        try (Connection connection = createConnectionWithTestData(true)) {

            int reservationId = createValidReservation(connection, 1);

            assertInvalidPassenger(
                    connection,
                    reservationId,
                    "Test Passenger",
                    null,
                    "MALE");
        }
    }

    @Test
    void shouldRejectInvalidPassengerGender() throws Exception {

        try (Connection connection = createConnectionWithTestData(true)) {

            int reservationId = createValidReservation(connection, 1);

            assertInvalidPassenger(
                    connection,
                    reservationId,
                    "Test Passenger",
                    "2001-05-15",
                    "INVALID");
        }
    }

    @Test
    void shouldRejectDuplicateSeatAllocationForOverlappingJourney()
            throws Exception {

        try (Connection connection = createConnectionWithTestData(true)) {

            int reservationId = createValidReservation(connection, 2);

            int firstPassengerId = insertPassenger(
                    connection,
                    reservationId,
                    "First Passenger",
                    "2001-05-15",
                    "MALE");

            int secondPassengerId = insertPassenger(
                    connection,
                    reservationId,
                    "Second Passenger",
                    "1998-08-20",
                    "FEMALE");

            int seatId = getSeatId(connection, 1, "S1");

            insertSeatAllocation(
                    connection, firstPassengerId, seatId, 1, 2);

            assertThrows(
                    SQLException.class,
                    () -> insertSeatAllocation(
                            connection, secondPassengerId, seatId, 1, 2));
        }
    }

    @Test
    void shouldAllowSameSeatNumberInDifferentTrainClasses()
            throws Exception {

        try (Connection connection = createConnectionWithTestData(true)) {

            int sleeperReservationId = createReservation(connection, 1, 1, "PNRSL12345");

            int acReservationId = createReservation(connection, 2, 1, "PNR3A12345");

            int sleeperPassengerId = insertPassenger(
                    connection,
                    sleeperReservationId,
                    "Sleeper Passenger",
                    "2001-05-15",
                    "MALE");

            int acPassengerId = insertPassenger(
                    connection,
                    acReservationId,
                    "AC Passenger",
                    "1998-08-20",
                    "FEMALE");

            int sleeperSeatId = getSeatId(connection, 1, "S1");
            int acSeatId = getSeatId(connection, 2, "S1");

            int firstAllocationRows = insertSeatAllocation(
                    connection, sleeperPassengerId, sleeperSeatId, 1, 2);

            int secondAllocationRows = insertSeatAllocation(
                    connection, acPassengerId, acSeatId, 1, 2);

            assertEquals(1, firstAllocationRows);
            assertEquals(1, secondAllocationRows);
        }
    }

    @Test
    void shouldAcceptValidPassengerRecord() throws Exception {

        try (Connection connection = createConnectionWithTestData(true)) {

            int reservationId = createValidReservation(connection, 1);

            int passengerId = insertPassenger(
                    connection,
                    reservationId,
                    "Test Passenger",
                    "2001-05-15",
                    "MALE");

            assertEquals(
                    1,
                    countPassengers(connection, reservationId));
            assertEquals(true, passengerId > 0);
        }
    }

    // Creates an in-memory database using the current application schema.
    // When includeSchedule is true, it also creates a complete route schedule.
    private Connection createConnectionWithTestData(boolean includeSchedule)
            throws SQLException {

        Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:");

        try {

            try (Statement statement = connection.createStatement()) {
                statement.execute("PRAGMA foreign_keys = ON");
            }

            DatabaseSchema.createTables(connection);

            insertTestUser(connection);
            insertTestTrain(connection);
            insertTestRoute(connection);

            insertTrainClass(connection, "SL", 2, 1000);
            insertTrainClass(connection, "3A", 2, 2000);

            insertPhysicalSeats(connection, 1);
            insertPhysicalSeats(connection, 2);

            if (includeSchedule) {
                insertTestSchedule(connection);
            }

            return connection;

        } catch (SQLException exception) {

            connection.close();
            throw exception;
        }
    }

    private void insertTestUser(Connection connection) throws SQLException {

        String sql = """
                INSERT INTO Users
                    (user_id, full_name, email, phone, password_hash)
                VALUES
                    (1, 'Test User', 'test@example.com',
                     '9876543210', 'sample_hash')
                """;

        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate(sql);
        }
    }

    private void insertTestTrain(Connection connection) throws SQLException {

        String sql = """
                INSERT INTO Trains
                    (train_id, train_number, train_name)
                VALUES
                    (1, '12701', 'Test Express')
                """;

        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate(sql);
        }
    }

    private void insertTestRoute(Connection connection) throws SQLException {

        String[] stations = {
                "HYB", "BZA", "MAS"
        };

        String[] stationNames = {
                "Hyderabad", "Vijayawada", "Chennai"
        };

        String stationSql = """
                INSERT INTO Stations
                    (station_id, station_code, station_name)
                VALUES (?, ?, ?)
                """;

        try (PreparedStatement statement = connection.prepareStatement(stationSql)) {

            for (int i = 0; i < stations.length; i++) {

                statement.setInt(1, i + 1);
                statement.setString(2, stations[i]);
                statement.setString(3, stationNames[i]);
                statement.executeUpdate();
            }
        }

        String routeSql = """
                INSERT INTO Train_Route_Stations
                    (train_id, station_id, stop_sequence,
                     distance_from_start_km)
                VALUES (?, ?, ?, ?)
                """;

        int[] distances = { 0, 100, 200 };

        try (PreparedStatement statement = connection.prepareStatement(routeSql)) {

            for (int i = 0; i < stations.length; i++) {

                statement.setInt(1, 1);
                statement.setInt(2, i + 1);
                statement.setInt(3, i + 1);
                statement.setInt(4, distances[i]);
                statement.executeUpdate();
            }
        }
    }

    // Inserts a train class and returns its generated ID.
    private int insertTrainClass(
            Connection connection,
            String classType,
            int totalSeats,
            int farePerKmPaise) throws SQLException {

        String sql = """
                INSERT INTO Train_Classes
                    (train_id, class_type, total_seats, fare_per_km_paise)
                VALUES (?, ?, ?, ?)
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, 1);
            statement.setString(2, classType);
            statement.setInt(3, totalSeats);
            statement.setInt(4, farePerKmPaise);

            statement.executeUpdate();
        }

        try (Statement statement = connection.createStatement();
                ResultSet resultSet = statement.executeQuery("SELECT last_insert_rowid()")) {

            if (resultSet.next()) {
                return resultSet.getInt(1);
            }
        }

        throw new SQLException("Unable to retrieve train class ID.");
    }

    private void assertInvalidTrainClass(
            Connection connection,
            String classType,
            int totalSeats,
            int farePerKmPaise) {

        assertThrows(
                SQLException.class,
                () -> insertTrainClass(
                        connection,
                        classType,
                        totalSeats,
                        farePerKmPaise));
    }

    private void insertPhysicalSeats(
            Connection connection,
            int trainClassId) throws SQLException {

        String sql = """
                INSERT INTO Train_Class_Seats
                    (train_class_id, seat_number)
                VALUES (?, ?)
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            for (String seatNumber : new String[] { "S1", "S2" }) {

                statement.setInt(1, trainClassId);
                statement.setString(2, seatNumber);
                statement.executeUpdate();
            }
        }
    }

    private int getSeatId(
            Connection connection,
            int trainClassId,
            String seatNumber) throws SQLException {

        String sql = """
                SELECT train_class_seat_id
                FROM Train_Class_Seats
                WHERE train_class_id = ?
                  AND seat_number = ?
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, trainClassId);
            statement.setString(2, seatNumber);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return resultSet.getInt("train_class_seat_id");
                }
            }
        }

        throw new SQLException("Unable to find the requested physical seat.");
    }

    private void insertTestSchedule(Connection connection)
            throws SQLException {

        String scheduleSql = """
                INSERT INTO Train_Schedules
                    (schedule_id, train_id, service_date,
                     direction, departure_datetime)
                VALUES
                    (1, 1, '2026-11-30',
                     'OUTBOUND', '2026-11-30T08:00:00')
                """;

        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate(scheduleSql);
        }

        String stopSql = """
                INSERT INTO Schedule_Stops
                    (schedule_id, station_id, stop_sequence,
                     arrival_datetime, departure_datetime)
                VALUES (?, ?, ?, ?, ?)
                """;

        String[] arrivals = {
                null,
                "2026-11-30T10:00:00",
                "2026-11-30T12:00:00"
        };

        String[] departures = {
                "2026-11-30T08:00:00",
                "2026-11-30T10:05:00",
                null
        };

        try (PreparedStatement statement = connection.prepareStatement(stopSql)) {

            for (int i = 0; i < 3; i++) {

                statement.setInt(1, 1);
                statement.setInt(2, i + 1);
                statement.setInt(3, i + 1);
                statement.setString(4, arrivals[i]);
                statement.setString(5, departures[i]);

                statement.executeUpdate();
            }
        }
    }

    // Creates a reservation using the current reservation table structure.
    private int createReservation(
            Connection connection,
            int trainClassId,
            int passengerCount,
            String pnr) throws SQLException {

        int farePerKmPaise = trainClassId == 1 ? 1000 : 2000;
        int distanceKm = 100;
        int totalFarePaise = distanceKm * farePerKmPaise * passengerCount;

        String sql = """
                INSERT INTO Reservations
                    (pnr, user_id, schedule_id, train_class_id,
                     boarding_station_id, destination_station_id,
                     booking_date, passenger_count, distance_km,
                     total_fare_paise, status)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, pnr);
            statement.setInt(2, 1);
            statement.setInt(3, 1);
            statement.setInt(4, trainClassId);
            statement.setInt(5, 1);
            statement.setInt(6, 2);
            statement.setString(7, "2026-11-19");
            statement.setInt(8, passengerCount);
            statement.setInt(9, distanceKm);
            statement.setInt(10, totalFarePaise);
            statement.setString(11, "BOOKED");

            statement.executeUpdate();
        }

        try (Statement statement = connection.createStatement();
                ResultSet resultSet = statement.executeQuery("SELECT last_insert_rowid()")) {

            if (resultSet.next()) {
                return resultSet.getInt(1);
            }
        }

        throw new SQLException("Unable to retrieve reservation ID.");
    }

    private int createValidReservation(
            Connection connection,
            int passengerCount) throws SQLException {

        return createReservation(
                connection,
                1,
                passengerCount,
                "PNRVALID" + passengerCount);
    }

    // Attempts to insert a reservation with invalid values.
    private void assertInvalidReservation(
            Connection connection,
            int passengerCount,
            int totalFarePaise,
            String status) throws SQLException {

        String sql = """
                INSERT INTO Reservations
                    (pnr, user_id, schedule_id, train_class_id,
                     boarding_station_id, destination_station_id,
                     booking_date, passenger_count, distance_km,
                     total_fare_paise, status)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, "PNRINVALID");
            statement.setInt(2, 1);
            statement.setInt(3, 1);
            statement.setInt(4, 1);
            statement.setInt(5, 1);
            statement.setInt(6, 2);
            statement.setString(7, "2026-11-19");
            statement.setInt(8, passengerCount);
            statement.setInt(9, 100);
            statement.setInt(10, totalFarePaise);
            statement.setString(11, status);

            assertThrows(SQLException.class, statement::executeUpdate);
        }
    }

    // Inserts a passenger and returns the generated passenger ID.
    private int insertPassenger(
            Connection connection,
            int reservationId,
            String passengerName,
            String dateOfBirth,
            String gender) throws SQLException {

        String sql = """
                INSERT INTO Reservation_Passengers
                    (reservation_id, passenger_name, date_of_birth, gender)
                VALUES (?, ?, ?, ?)
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, reservationId);
            statement.setString(2, passengerName);
            statement.setString(3, dateOfBirth);
            statement.setString(4, gender);

            statement.executeUpdate();
        }

        try (Statement statement = connection.createStatement();
                ResultSet resultSet = statement.executeQuery("SELECT last_insert_rowid()")) {

            if (resultSet.next()) {
                return resultSet.getInt(1);
            }
        }

        throw new SQLException("Unable to retrieve passenger ID.");
    }

    private void assertInvalidPassenger(
            Connection connection,
            int reservationId,
            String passengerName,
            String dateOfBirth,
            String gender) {

        assertThrows(
                SQLException.class,
                () -> insertPassenger(
                        connection,
                        reservationId,
                        passengerName,
                        dateOfBirth,
                        gender));
    }

    private int countPassengers(
            Connection connection,
            int reservationId) throws SQLException {

        String sql = """
                SELECT COUNT(*)
                FROM Reservation_Passengers
                WHERE reservation_id = ?
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, reservationId);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return resultSet.getInt(1);
                }
            }
        }

        return 0;
    }

    // Creates a physical seat allocation for a passenger's journey segment.
    private int insertSeatAllocation(
            Connection connection,
            int passengerId,
            int seatId,
            int boardingSequence,
            int destinationSequence) throws SQLException {

        String sql = """
                INSERT INTO Reservation_Seat_Allocations
                    (passenger_id, schedule_id, train_class_seat_id,
                     boarding_sequence, destination_sequence)
                VALUES (?, ?, ?, ?, ?)
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, passengerId);
            statement.setInt(2, 1);
            statement.setInt(3, seatId);
            statement.setInt(4, boardingSequence);
            statement.setInt(5, destinationSequence);

            return statement.executeUpdate();
        }
    }
}
