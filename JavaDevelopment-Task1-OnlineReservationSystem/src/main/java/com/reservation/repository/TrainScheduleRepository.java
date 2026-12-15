
package com.reservation.repository;

import com.reservation.database.DatabaseConnection;
import com.reservation.model.TrainSchedule;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

public class TrainScheduleRepository {

    // Add a new train schedule.
    public boolean addSchedule(TrainSchedule schedule)
            throws SQLException {

        String sql = """
                INSERT INTO Train_Schedules (
                    train_id,
                    service_date,
                    direction,
                    departure_datetime,
                    return_of_schedule_id
                )
                VALUES (?, ?, ?, ?, ?)
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, schedule.getTrainId());
            statement.setString(2, schedule.getServiceDate());
            statement.setString(3, schedule.getDirection());
            statement.setString(4, schedule.getDepartureDateTime());

            if (schedule.getReturnOfScheduleId() == null) {
                statement.setNull(5, Types.INTEGER);
            } else {
                statement.setInt(
                        5, schedule.getReturnOfScheduleId());
            }

            return statement.executeUpdate() == 1;
        }
    }

    // Check whether a schedule exists for a train, date and direction.
    public boolean existsByTrainIdAndServiceDateAndDirection(
            int trainId,
            String serviceDate,
            String direction) throws SQLException {

        String sql = """
                SELECT 1
                FROM Train_Schedules
                WHERE train_id = ?
                  AND service_date = ?
                  AND direction = ?
                LIMIT 1
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, trainId);
            statement.setString(2, serviceDate);
            statement.setString(3, direction);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    // Check for another schedule with the same train, date and direction,
    // excluding the current schedule during an update.
    public boolean existsByTrainIdAndServiceDateAndDirectionExcludingSchedule(
            int trainId,
            String serviceDate,
            String direction,
            int scheduleId) throws SQLException {

        String sql = """
                SELECT 1
                FROM Train_Schedules
                WHERE train_id = ?
                  AND service_date = ?
                  AND direction = ?
                  AND schedule_id != ?
                LIMIT 1
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, trainId);
            statement.setString(2, serviceDate);
            statement.setString(3, direction);
            statement.setInt(4, scheduleId);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    // Retrieve all train schedules with their train details.
    public List<TrainSchedule> getAllSchedules() throws SQLException {

        List<TrainSchedule> schedules = new ArrayList<>();

        String sql = """
                SELECT
                    ts.schedule_id,
                    ts.train_id,
                    ts.service_date,
                    ts.direction,
                    ts.departure_datetime,
                    ts.return_of_schedule_id,
                    t.train_number,
                    t.train_name
                FROM Train_Schedules ts
                INNER JOIN Trains t
                    ON ts.train_id = t.train_id
                ORDER BY ts.departure_datetime
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                schedules.add(mapSchedule(resultSet));
            }
        }

        return schedules;
    }

    // Retrieve upcoming schedules for booking.
    // Class and segment availability must be checked separately.
    public List<TrainSchedule> getAvailableSchedulesForBooking()
            throws SQLException {

        List<TrainSchedule> schedules = new ArrayList<>();

        String sql = """
                SELECT
                    ts.schedule_id,
                    ts.train_id,
                    ts.service_date,
                    ts.direction,
                    ts.departure_datetime,
                    ts.return_of_schedule_id,
                    t.train_number,
                    t.train_name
                FROM Train_Schedules ts
                INNER JOIN Trains t
                    ON ts.train_id = t.train_id
                WHERE datetime(ts.departure_datetime)
                      >= datetime('now', 'localtime')
                  AND (
                      SELECT COUNT(*)
                      FROM Schedule_Stops stop
                      WHERE stop.schedule_id = ts.schedule_id
                  ) >= 2
                  AND (
                      SELECT COUNT(*)
                      FROM Schedule_Stops stop
                      WHERE stop.schedule_id = ts.schedule_id
                  ) = (
                      SELECT COUNT(*)
                      FROM Train_Route_Stations route
                      WHERE route.train_id = ts.train_id
                  )
                ORDER BY ts.departure_datetime
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                schedules.add(mapSchedule(resultSet));
            }
        }

        return schedules;
    }

    // Retrieve complete outbound schedules that can be linked to a return.
    public List<TrainSchedule> getCompletedOutboundSchedulesByTrainId(
            int trainId) throws SQLException {

        List<TrainSchedule> schedules = new ArrayList<>();

        String sql = """
                SELECT
                    ts.schedule_id,
                    ts.train_id,
                    ts.service_date,
                    ts.direction,
                    ts.departure_datetime,
                    ts.return_of_schedule_id,
                    t.train_number,
                    t.train_name
                FROM Train_Schedules ts
                INNER JOIN Trains t
                    ON ts.train_id = t.train_id
                WHERE ts.train_id = ?
                  AND ts.direction = 'OUTBOUND'
                  AND (
                      SELECT COUNT(*)
                      FROM Schedule_Stops stop
                      WHERE stop.schedule_id = ts.schedule_id
                  ) >= 2
                  AND (
                      SELECT COUNT(*)
                      FROM Schedule_Stops stop
                      WHERE stop.schedule_id = ts.schedule_id
                  ) = (
                      SELECT COUNT(*)
                      FROM Train_Route_Stations route
                      WHERE route.train_id = ts.train_id
                  )
                  AND EXISTS (
                      SELECT 1
                      FROM Schedule_Stops terminal
                      WHERE terminal.schedule_id = ts.schedule_id
                        AND terminal.stop_sequence = (
                            SELECT MAX(last_stop.stop_sequence)
                            FROM Schedule_Stops last_stop
                            WHERE last_stop.schedule_id = ts.schedule_id
                        )
                        AND terminal.arrival_datetime IS NOT NULL
                  )
                ORDER BY ts.departure_datetime
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, trainId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    schedules.add(mapSchedule(resultSet));
                }
            }
        }

        return schedules;
    }

    // Retrieve the final arrival time recorded for an outbound schedule.
    public LocalDateTime getTerminalArrivalDateTime(int scheduleId)
            throws SQLException {

        String sql = """
                SELECT arrival_datetime
                FROM Schedule_Stops
                WHERE schedule_id = ?
                ORDER BY stop_sequence DESC
                LIMIT 1
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, scheduleId);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return parseDatabaseDateTime(
                            resultSet.getString("arrival_datetime"));
                }
            }
        }

        return null;
    }

    // Accept ISO text plus legacy epoch-millisecond values from older builds.
    private LocalDateTime parseDatabaseDateTime(String value)
            throws SQLException {

        if (value == null || value.isBlank()) {
            return null;
        }

        try {
            if (value.matches("-?\\d+")) {
                return new java.sql.Timestamp(Long.parseLong(value))
                        .toLocalDateTime();
            }

            return LocalDateTime.parse(value.replace(' ', 'T'));

        } catch (NumberFormatException | DateTimeParseException exception) {
            throw new SQLException(
                    "Invalid terminal arrival date-time: " + value,
                    exception);
        }
    }

    // Find a schedule using its ID.
    public TrainSchedule getScheduleById(int scheduleId)
            throws SQLException {

        String sql = """
                SELECT
                    ts.schedule_id,
                    ts.train_id,
                    ts.service_date,
                    ts.direction,
                    ts.departure_datetime,
                    ts.return_of_schedule_id,
                    t.train_number,
                    t.train_name
                FROM Train_Schedules ts
                INNER JOIN Trains t
                    ON ts.train_id = t.train_id
                WHERE ts.schedule_id = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, scheduleId);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return mapSchedule(resultSet);
                }
            }
        }

        return null;
    }

    // Update an existing train schedule.
    public boolean updateSchedule(TrainSchedule schedule)
            throws SQLException {

        String sql = """
                UPDATE Train_Schedules
                SET train_id = ?,
                    service_date = ?,
                    direction = ?,
                    departure_datetime = ?,
                    return_of_schedule_id = ?
                WHERE schedule_id = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, schedule.getTrainId());
            statement.setString(2, schedule.getServiceDate());
            statement.setString(3, schedule.getDirection());
            statement.setString(4, schedule.getDepartureDateTime());

            if (schedule.getReturnOfScheduleId() == null) {
                statement.setNull(5, Types.INTEGER);
            } else {
                statement.setInt(
                        5, schedule.getReturnOfScheduleId());
            }

            statement.setInt(6, schedule.getScheduleId());

            return statement.executeUpdate() == 1;
        }
    }

    // Delete a schedule using its ID.
    public boolean deleteSchedule(int scheduleId)
            throws SQLException {

        String sql = """
                DELETE FROM Train_Schedules
                WHERE schedule_id = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, scheduleId);

            return statement.executeUpdate() == 1;
        }
    }

    // Convert a database row into a TrainSchedule object.
    private TrainSchedule mapSchedule(ResultSet resultSet)
            throws SQLException {

        int returnScheduleId = resultSet.getInt("return_of_schedule_id");

        Integer returnOfScheduleId = resultSet.wasNull() ? null : returnScheduleId;

        return new TrainSchedule(
                resultSet.getInt("schedule_id"),
                resultSet.getInt("train_id"),
                resultSet.getString("train_number"),
                resultSet.getString("train_name"),
                resultSet.getString("service_date"),
                resultSet.getString("direction"),
                resultSet.getString("departure_datetime"),
                returnOfScheduleId);
    }
}