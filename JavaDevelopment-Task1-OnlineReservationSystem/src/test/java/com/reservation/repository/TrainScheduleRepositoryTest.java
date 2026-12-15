package com.reservation.repository;

import com.reservation.database.DatabaseConnection;
import com.reservation.database.DatabaseSchema;
import com.reservation.model.TrainSchedule;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TrainScheduleRepositoryTest {

    private TrainScheduleRepository repository;
    private int trainId;
    private final List<Integer> stationIds = new ArrayList<>();
    private final List<Integer> scheduleIds = new ArrayList<>();

    @BeforeEach
    void setUp() throws SQLException {
        DatabaseSchema.createTables();
        repository = new TrainScheduleRepository();
    }

    @AfterEach
    void tearDown() throws SQLException {

        try (Connection connection = DatabaseConnection.getConnection()) {
            for (int scheduleId : scheduleIds) {
                executeDelete(
                        connection,
                        "DELETE FROM Train_Schedules WHERE schedule_id = ?",
                        scheduleId);
            }

            if (trainId > 0) {
                executeDelete(
                        connection,
                        "DELETE FROM Train_Route_Stations WHERE train_id = ?",
                        trainId);
            }

            for (int stationId : stationIds) {
                executeDelete(
                        connection,
                        "DELETE FROM Stations WHERE station_id = ?",
                        stationId);
            }

            if (trainId > 0) {
                executeDelete(
                        connection,
                        "DELETE FROM Trains WHERE train_id = ?",
                        trainId);
            }
        }
    }

    @Test
    void shouldOnlyReturnSchedulesWithCompleteStopsForBooking()
            throws Exception {

        String suffix = UUID.randomUUID().toString().substring(0, 8);

        try (Connection connection = DatabaseConnection.getConnection()) {

            trainId = insertAndReturnId(
                    connection,
                    "INSERT INTO Trains (train_number, train_name) VALUES (?, ?)",
                    "BOOK-" + suffix,
                    "Booking Test Express");

            int firstStationId = insertAndReturnId(
                    connection,
                    "INSERT INTO Stations (station_code, station_name) VALUES (?, ?)",
                    "A" + suffix,
                    "First Station");

            int secondStationId = insertAndReturnId(
                    connection,
                    "INSERT INTO Stations (station_code, station_name) VALUES (?, ?)",
                    "B" + suffix,
                    "Second Station");

            stationIds.add(firstStationId);
            stationIds.add(secondStationId);

            insertRouteStation(connection, firstStationId, 1, 0);
            insertRouteStation(connection, secondStationId, 2, 100);

            LocalDateTime completeDeparture = LocalDateTime.now()
                    .plusDays(5)
                    .withSecond(0)
                    .withNano(0);

            LocalDateTime incompleteDeparture = completeDeparture.plusDays(1);

            int completeScheduleId = insertSchedule(
                    connection,
                    completeDeparture);
            int incompleteScheduleId = insertSchedule(
                    connection,
                    incompleteDeparture);

            scheduleIds.add(completeScheduleId);
            scheduleIds.add(incompleteScheduleId);

            insertStop(
                    connection,
                    completeScheduleId,
                    firstStationId,
                    1,
                    null,
                    completeDeparture);

            insertStop(
                    connection,
                    completeScheduleId,
                    secondStationId,
                    2,
                    completeDeparture.plusHours(2),
                    null);

            List<Integer> availableIds = repository
                    .getAvailableSchedulesForBooking()
                    .stream()
                    .map(TrainSchedule::getScheduleId)
                    .toList();

            assertTrue(availableIds.contains(completeScheduleId));
            assertFalse(availableIds.contains(incompleteScheduleId));
        }
    }

    private int insertSchedule(
            Connection connection,
            LocalDateTime departure) throws SQLException {

        return insertAndReturnId(
                connection,
                """
                        INSERT INTO Train_Schedules (
                            train_id,
                            service_date,
                            direction,
                            departure_datetime,
                            return_of_schedule_id
                        ) VALUES (?, ?, 'OUTBOUND', ?, NULL)
                        """,
                trainId,
                departure.toLocalDate().toString(),
                departure.toString());
    }

    private void insertRouteStation(
            Connection connection,
            int stationId,
            int sequence,
            int distance) throws SQLException {

        try (PreparedStatement statement = connection.prepareStatement(
                """
                        INSERT INTO Train_Route_Stations (
                            train_id, station_id, stop_sequence,
                            distance_from_start_km
                        ) VALUES (?, ?, ?, ?)
                        """)) {

            statement.setInt(1, trainId);
            statement.setInt(2, stationId);
            statement.setInt(3, sequence);
            statement.setInt(4, distance);
            statement.executeUpdate();
        }
    }

    private void insertStop(
            Connection connection,
            int scheduleId,
            int stationId,
            int sequence,
            LocalDateTime arrival,
            LocalDateTime departure) throws SQLException {

        try (PreparedStatement statement = connection.prepareStatement(
                """
                        INSERT INTO Schedule_Stops (
                            schedule_id, station_id, stop_sequence,
                            arrival_datetime, departure_datetime
                        ) VALUES (?, ?, ?, ?, ?)
                        """)) {

            statement.setInt(1, scheduleId);
            statement.setInt(2, stationId);
            statement.setInt(3, sequence);
            statement.setString(4, arrival == null ? null : arrival.toString());
            statement.setString(5, departure == null ? null : departure.toString());
            statement.executeUpdate();
        }
    }

    private int insertAndReturnId(
            Connection connection,
            String sql,
            Object... values) throws SQLException {

        try (PreparedStatement statement = connection.prepareStatement(
                sql,
                PreparedStatement.RETURN_GENERATED_KEYS)) {

            for (int index = 0; index < values.length; index++) {
                statement.setObject(index + 1, values[index]);
            }

            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Unable to read generated ID.");
                }

                return keys.getInt(1);
            }
        }
    }

    private void executeDelete(
            Connection connection,
            String sql,
            int id) throws SQLException {

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            statement.executeUpdate();
        }
    }
}