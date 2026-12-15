
package com.reservation.repository;

import com.reservation.database.DatabaseConnection;
import com.reservation.model.ScheduleStop;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

public class ScheduleStopRepository {

    // Add a station stop to a train schedule.
    public boolean addScheduleStop(ScheduleStop scheduleStop)
            throws SQLException {

        try (Connection connection = DatabaseConnection.getConnection()) {
            return addScheduleStop(connection, scheduleStop);
        }
    }

    // Add a station stop using an existing transaction connection.
    public boolean addScheduleStop(
            Connection connection,
            ScheduleStop scheduleStop) throws SQLException {

        String sql = """
                INSERT INTO Schedule_Stops (
                    schedule_id,
                    station_id,
                    stop_sequence,
                    arrival_datetime,
                    departure_datetime
                )
                VALUES (?, ?, ?, ?, ?)
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, scheduleStop.getScheduleId());
            statement.setInt(2, scheduleStop.getStationId());
            statement.setInt(3, scheduleStop.getStopSequence());

            setDateTime(
                    statement,
                    4,
                    scheduleStop.getArrivalDatetime());

            setDateTime(
                    statement,
                    5,
                    scheduleStop.getDepartureDatetime());

            return statement.executeUpdate() == 1;
        }
    }

    // Replace every stop for a schedule as one atomic operation.
    public void replaceScheduleStops(
            int scheduleId,
            List<ScheduleStop> stops) throws SQLException {

        String deleteSql = """
                DELETE FROM Schedule_Stops
                WHERE schedule_id = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {
                try (PreparedStatement statement = connection.prepareStatement(deleteSql)) {
                    statement.setInt(1, scheduleId);
                    statement.executeUpdate();
                }

                for (ScheduleStop stop : stops) {
                    if (!addScheduleStop(connection, stop)) {
                        throw new SQLException(
                                "Unable to save schedule stop "
                                        + stop.getStopSequence() + ".");
                    }
                }

                connection.commit();

            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;

            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    // Retrieve all stops for a schedule in station order.
    public List<ScheduleStop> getStopsByScheduleId(int scheduleId)
            throws SQLException {

        List<ScheduleStop> stops = new ArrayList<>();

        String sql = """
                SELECT
                    ss.schedule_stop_id,
                    ss.schedule_id,
                    ss.station_id,
                    s.station_code,
                    s.station_name,
                    ss.stop_sequence,
                    ss.arrival_datetime,
                    ss.departure_datetime
                FROM Schedule_Stops ss
                INNER JOIN Stations s
                    ON ss.station_id = s.station_id
                WHERE ss.schedule_id = ?
                ORDER BY ss.stop_sequence
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, scheduleId);

            try (ResultSet resultSet = statement.executeQuery()) {

                while (resultSet.next()) {
                    stops.add(mapScheduleStop(resultSet));
                }
            }
        }

        return stops;
    }

    // Retrieve one schedule stop using its ID.
    public ScheduleStop getScheduleStopById(int scheduleStopId)
            throws SQLException {

        String sql = """
                SELECT
                    ss.schedule_stop_id,
                    ss.schedule_id,
                    ss.station_id,
                    s.station_code,
                    s.station_name,
                    ss.stop_sequence,
                    ss.arrival_datetime,
                    ss.departure_datetime
                FROM Schedule_Stops ss
                INNER JOIN Stations s
                    ON ss.station_id = s.station_id
                WHERE ss.schedule_stop_id = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, scheduleStopId);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return mapScheduleStop(resultSet);
                }
            }
        }

        return null;
    }

    // Set a nullable date-time parameter.
    private void setDateTime(
            PreparedStatement statement,
            int parameterIndex,
            java.time.LocalDateTime dateTime) throws SQLException {

        if (dateTime == null) {
            statement.setNull(parameterIndex, Types.VARCHAR);
        } else {
            // SQLite has no native TIMESTAMP type. Store an ISO-8601 string so
            // both Java and SQLite's datetime functions interpret it reliably.
            statement.setString(parameterIndex, dateTime.toString());
        }
    }

    // Convert a database row into a ScheduleStop object.
    private ScheduleStop mapScheduleStop(ResultSet resultSet)
            throws SQLException {

        return new ScheduleStop(
                resultSet.getInt("schedule_stop_id"),
                resultSet.getInt("schedule_id"),
                resultSet.getInt("station_id"),
                resultSet.getString("station_code"),
                resultSet.getString("station_name"),
                resultSet.getInt("stop_sequence"),
                getDateTime(resultSet, "arrival_datetime"),
                getDateTime(resultSet, "departure_datetime"));
    }

    // Read ISO text and legacy epoch-millisecond values written by setTimestamp.
    private LocalDateTime getDateTime(
            ResultSet resultSet,
            String columnName) throws SQLException {

        String value = resultSet.getString(columnName);

        if (value == null || value.isBlank()) {
            return null;
        }

        try {
            if (value.matches("-?\\d+")) {
                return new Timestamp(Long.parseLong(value))
                        .toLocalDateTime();
            }

            return LocalDateTime.parse(value.replace(' ', 'T'));

        } catch (NumberFormatException | DateTimeParseException exception) {
            throw new SQLException(
                    "Invalid date-time stored in " + columnName + ": " + value,
                    exception);
        }
    }
}