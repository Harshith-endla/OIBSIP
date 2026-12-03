
package com.reservation.repository;

import com.reservation.database.DatabaseConnection;
import com.reservation.model.TrainScheduleClass;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class TrainScheduleClassRepository {

    // Add a class to a train schedule.
    public boolean addScheduleClass(TrainScheduleClass scheduleClass)
            throws SQLException {

        String sql = """
                INSERT INTO Train_Schedule_Classes
                (schedule_id, class_type, total_seats,
                 available_seats, fare_per_seat)
                VALUES (?, ?, ?, ?, ?)
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, scheduleClass.getScheduleId());
            statement.setString(2, scheduleClass.getClassType());
            statement.setInt(3, scheduleClass.getTotalSeats());
            statement.setInt(4, scheduleClass.getAvailableSeats());
            statement.setDouble(5, scheduleClass.getFarePerSeat());

            return statement.executeUpdate() == 1;
        }
    }

    // Retrieve all classes belonging to a schedule.
    public List<TrainScheduleClass> getClassesByScheduleId(int scheduleId)
            throws SQLException {

        List<TrainScheduleClass> classes = new ArrayList<>();

        String sql = """
                SELECT schedule_class_id, schedule_id, class_type,
                       total_seats, available_seats, fare_per_seat
                FROM Train_Schedule_Classes
                WHERE schedule_id = ?
                ORDER BY fare_per_seat
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, scheduleId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    classes.add(mapScheduleClass(resultSet));
                }
            }
        }

        return classes;
    }

    // Retrieve a schedule class using its ID.
    public TrainScheduleClass getScheduleClassById(int scheduleClassId)
            throws SQLException {

        String sql = """
                SELECT schedule_class_id, schedule_id, class_type,
                       total_seats, available_seats, fare_per_seat
                FROM Train_Schedule_Classes
                WHERE schedule_class_id = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, scheduleClassId);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapScheduleClass(resultSet);
                }
            }
        }

        return null;
    }

    // Check whether a class type already exists for a schedule.
    public boolean existsByScheduleIdAndClassType(
            int scheduleId,
            String classType) throws SQLException {

        String sql = """
                SELECT 1
                FROM Train_Schedule_Classes
                WHERE schedule_id = ?
                  AND class_type = ?
                LIMIT 1
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, scheduleId);
            statement.setString(2, classType);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    // Update class capacity and fare.
    public boolean updateScheduleClass(TrainScheduleClass scheduleClass)
            throws SQLException {

        String sql = """
                UPDATE Train_Schedule_Classes
                SET class_type = ?,
                    total_seats = ?,
                    available_seats = ?,
                    fare_per_seat = ?
                WHERE schedule_class_id = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, scheduleClass.getClassType());
            statement.setInt(2, scheduleClass.getTotalSeats());
            statement.setInt(3, scheduleClass.getAvailableSeats());
            statement.setDouble(4, scheduleClass.getFarePerSeat());
            statement.setInt(5, scheduleClass.getScheduleClassId());

            return statement.executeUpdate() == 1;
        }
    }

    // Delete a schedule class using its ID.
    public boolean deleteScheduleClass(int scheduleClassId)
            throws SQLException {

        String sql = """
                DELETE FROM Train_Schedule_Classes
                WHERE schedule_class_id = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, scheduleClassId);

            return statement.executeUpdate() == 1;
        }
    }

    // Convert a database row into a TrainScheduleClass object.
    private TrainScheduleClass mapScheduleClass(ResultSet resultSet)
            throws SQLException {

        return new TrainScheduleClass(
                resultSet.getInt("schedule_class_id"),
                resultSet.getInt("schedule_id"),
                resultSet.getString("class_type"),
                resultSet.getInt("total_seats"),
                resultSet.getInt("available_seats"),
                resultSet.getDouble("fare_per_seat"));
    }
}
