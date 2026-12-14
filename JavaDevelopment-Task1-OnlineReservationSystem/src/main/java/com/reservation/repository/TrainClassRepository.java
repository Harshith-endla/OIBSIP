
package com.reservation.repository;

import com.reservation.database.DatabaseConnection;
import com.reservation.model.TrainClass;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class TrainClassRepository {

    // Add a class configuration to a train.
    public boolean addTrainClass(TrainClass trainClass)
            throws SQLException {

        String sql = """
                INSERT INTO Train_Classes (
                    train_id,
                    class_type,
                    total_seats,
                    fare_per_km_paise
                )
                VALUES (?, ?, ?, ?)
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, trainClass.getTrainId());
            statement.setString(2, trainClass.getClassType());
            statement.setInt(3, trainClass.getTotalSeats());
            statement.setLong(4, trainClass.getFarePerKmPaise());

            return statement.executeUpdate() == 1;
        }
    }

    // Add a class configuration using an existing transaction connection.
    // Returns the generated train_class_id.
    public int addTrainClass(
            Connection connection,
            TrainClass trainClass) throws SQLException {

        String sql = """
                INSERT INTO Train_Classes (
                    train_id,
                    class_type,
                    total_seats,
                    fare_per_km_paise
                )
                VALUES (?, ?, ?, ?)
                """;

        try (PreparedStatement statement = connection.prepareStatement(
                sql, Statement.RETURN_GENERATED_KEYS)) {

            statement.setInt(1, trainClass.getTrainId());
            statement.setString(2, trainClass.getClassType());
            statement.setInt(3, trainClass.getTotalSeats());
            statement.setLong(4, trainClass.getFarePerKmPaise());

            int affectedRows = statement.executeUpdate();

            if (affectedRows != 1) {
                throw new SQLException(
                        "Failed to insert train class configuration.");
            }

            try (ResultSet generatedKeys = statement.getGeneratedKeys()) {

                if (generatedKeys.next()) {
                    return generatedKeys.getInt(1);
                }
            }
        }

        throw new SQLException(
                "Failed to retrieve the generated train class ID.");
    }

    // Check whether a class type already exists for a train.
    public boolean existsByTrainIdAndClassType(
            int trainId,
            String classType) throws SQLException {

        String sql = """
                SELECT 1
                FROM Train_Classes
                WHERE train_id = ?
                  AND class_type = ?
                LIMIT 1
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, trainId);
            statement.setString(2, classType);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    // Check whether another class configuration uses the same
    // class type for the selected train.
    public boolean existsByTrainIdAndClassTypeExcludingId(
            int trainId,
            String classType,
            int trainClassId) throws SQLException {

        String sql = """
                SELECT 1
                FROM Train_Classes
                WHERE train_id = ?
                  AND class_type = ?
                  AND train_class_id <> ?
                LIMIT 1
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, trainId);
            statement.setString(2, classType);
            statement.setInt(3, trainClassId);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    // Retrieve all class configurations.
    public List<TrainClass> getAllTrainClasses()
            throws SQLException {

        List<TrainClass> trainClasses = new ArrayList<>();

        String sql = """
                SELECT train_class_id,
                       train_id,
                       class_type,
                       total_seats,
                       fare_per_km_paise
                FROM Train_Classes
                ORDER BY train_id, class_type
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                trainClasses.add(mapTrainClass(resultSet));
            }
        }

        return trainClasses;
    }

    // Retrieve class configurations belonging to a train.
    public List<TrainClass> getTrainClassesByTrainId(int trainId)
            throws SQLException {

        List<TrainClass> trainClasses = new ArrayList<>();

        String sql = """
                SELECT train_class_id,
                       train_id,
                       class_type,
                       total_seats,
                       fare_per_km_paise
                FROM Train_Classes
                WHERE train_id = ?
                ORDER BY class_type
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, trainId);

            try (ResultSet resultSet = statement.executeQuery()) {

                while (resultSet.next()) {
                    trainClasses.add(mapTrainClass(resultSet));
                }
            }
        }

        return trainClasses;
    }

    // Retrieve a class configuration using its ID.
    public TrainClass getTrainClassById(int trainClassId)
            throws SQLException {

        String sql = """
                SELECT train_class_id,
                       train_id,
                       class_type,
                       total_seats,
                       fare_per_km_paise
                FROM Train_Classes
                WHERE train_class_id = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, trainClassId);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return mapTrainClass(resultSet);
                }
            }
        }

        return null;
    }

    // Retrieve a class configuration using an existing transaction connection.
    public TrainClass getTrainClassById(
            Connection connection,
            int trainClassId) throws SQLException {

        String sql = """
                SELECT train_class_id,
                       train_id,
                       class_type,
                       total_seats,
                       fare_per_km_paise
                FROM Train_Classes
                WHERE train_class_id = ?
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, trainClassId);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return mapTrainClass(resultSet);
                }
            }
        }

        return null;
    }

    // Update an existing train class configuration.
    public boolean updateTrainClass(TrainClass trainClass)
            throws SQLException {

        try (Connection connection = DatabaseConnection.getConnection()) {
            return updateTrainClass(connection, trainClass);
        }
    }

    // Update a train class using an existing transaction connection.
    public boolean updateTrainClass(
            Connection connection,
            TrainClass trainClass) throws SQLException {

        String sql = """
                UPDATE Train_Classes
                SET train_id = ?,
                    class_type = ?,
                    total_seats = ?,
                    fare_per_km_paise = ?
                WHERE train_class_id = ?
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, trainClass.getTrainId());
            statement.setString(2, trainClass.getClassType());
            statement.setInt(3, trainClass.getTotalSeats());
            statement.setLong(4, trainClass.getFarePerKmPaise());
            statement.setInt(5, trainClass.getTrainClassId());

            return statement.executeUpdate() == 1;
        }
    }

    // Delete a train class configuration.
    public boolean deleteTrainClass(int trainClassId)
            throws SQLException {

        String sql = """
                DELETE FROM Train_Classes
                WHERE train_class_id = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, trainClassId);

            return statement.executeUpdate() == 1;
        }
    }

    // Convert a database row into a TrainClass object.
    private TrainClass mapTrainClass(ResultSet resultSet)
            throws SQLException {

        return new TrainClass(
                resultSet.getInt("train_class_id"),
                resultSet.getInt("train_id"),
                resultSet.getString("class_type"),
                resultSet.getInt("total_seats"),
                resultSet.getLong("fare_per_km_paise"));
    }
}
