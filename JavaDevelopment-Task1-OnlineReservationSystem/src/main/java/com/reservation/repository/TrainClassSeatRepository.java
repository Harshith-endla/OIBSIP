
package com.reservation.repository;

import com.reservation.database.DatabaseConnection;
import com.reservation.model.TrainClassSeat;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class TrainClassSeatRepository {

    // Add one physical seat to a train class.
    public boolean addSeat(TrainClassSeat seat)
            throws SQLException {

        String sql = """
                INSERT INTO Train_Class_Seats (
                    train_class_id,
                    seat_number
                )
                VALUES (?, ?)
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, seat.getTrainClassId());
            statement.setString(2, seat.getSeatNumber());

            return statement.executeUpdate() == 1;
        }
    }

    // Add one physical seat using an existing transaction connection.
    public boolean addSeat(
            Connection connection,
            TrainClassSeat seat) throws SQLException {

        String sql = """
                INSERT INTO Train_Class_Seats (
                    train_class_id,
                    seat_number
                )
                VALUES (?, ?)
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, seat.getTrainClassId());
            statement.setString(2, seat.getSeatNumber());

            int affectedRows = statement.executeUpdate();

            if (affectedRows != 1) {
                throw new SQLException(
                        "Failed to insert physical seat.");
            }

            return true;
        }
    }

    // Retrieve all physical seats belonging to a train class.
    public List<TrainClassSeat> getSeatsByTrainClassId(int trainClassId)
            throws SQLException {

        List<TrainClassSeat> seats = new ArrayList<>();

        String sql = """
                SELECT
                    train_class_seat_id,
                    train_class_id,
                    seat_number
                FROM Train_Class_Seats
                WHERE train_class_id = ?
                ORDER BY train_class_seat_id
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, trainClassId);

            try (ResultSet resultSet = statement.executeQuery()) {

                while (resultSet.next()) {
                    seats.add(mapTrainClassSeat(resultSet));
                }
            }
        }

        return seats;
    }

    // Retrieve all physical seats using an existing transaction connection.
    public List<TrainClassSeat> getSeatsByTrainClassId(
            Connection connection,
            int trainClassId) throws SQLException {

        List<TrainClassSeat> seats = new ArrayList<>();

        String sql = """
                SELECT
                    train_class_seat_id,
                    train_class_id,
                    seat_number
                FROM Train_Class_Seats
                WHERE train_class_id = ?
                ORDER BY train_class_seat_id
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, trainClassId);

            try (ResultSet resultSet = statement.executeQuery()) {

                while (resultSet.next()) {
                    seats.add(mapTrainClassSeat(resultSet));
                }
            }
        }

        return seats;
    }

    // Retrieve unallocated physical seats, starting with the highest
    // numeric seat number.
    public List<TrainClassSeat> getUnallocatedSeatsByTrainClassId(
            Connection connection,
            int trainClassId) throws SQLException {

        List<TrainClassSeat> seats = new ArrayList<>();

        String sql = """
                SELECT
                    seat.train_class_seat_id,
                    seat.train_class_id,
                    seat.seat_number
                FROM Train_Class_Seats seat
                WHERE seat.train_class_id = ?
                  AND NOT EXISTS (
                      SELECT 1
                      FROM Reservation_Seat_Allocations allocation
                      WHERE allocation.train_class_seat_id =
                            seat.train_class_seat_id
                  )
                ORDER BY
                    CAST(seat.seat_number AS INTEGER) DESC,
                    seat.train_class_seat_id DESC
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, trainClassId);

            try (ResultSet resultSet = statement.executeQuery()) {

                while (resultSet.next()) {
                    seats.add(mapTrainClassSeat(resultSet));
                }
            }
        }

        return seats;
    }

    // Check whether a seat number already exists in a train class.
    public boolean existsByTrainClassIdAndSeatNumber(
            int trainClassId,
            String seatNumber) throws SQLException {

        String sql = """
                SELECT 1
                FROM Train_Class_Seats
                WHERE train_class_id = ?
                  AND seat_number = ?
                LIMIT 1
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, trainClassId);
            statement.setString(2, seatNumber);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    // Check whether a seat number exists using an existing transaction connection.
    public boolean existsByTrainClassIdAndSeatNumber(
            Connection connection,
            int trainClassId,
            String seatNumber) throws SQLException {

        String sql = """
                SELECT 1
                FROM Train_Class_Seats
                WHERE train_class_id = ?
                  AND seat_number = ?
                LIMIT 1
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, trainClassId);
            statement.setString(2, seatNumber);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    // Delete one physical seat using its ID.
    public boolean deleteSeat(int trainClassSeatId)
            throws SQLException {

        String sql = """
                DELETE FROM Train_Class_Seats
                WHERE train_class_seat_id = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, trainClassSeatId);

            return statement.executeUpdate() == 1;
        }
    }

    // Delete one physical seat using an existing transaction connection.
    public boolean deleteSeat(
            Connection connection,
            int trainClassSeatId) throws SQLException {

        String sql = """
                DELETE FROM Train_Class_Seats
                WHERE train_class_seat_id = ?
                  AND NOT EXISTS (
                      SELECT 1
                      FROM Reservation_Seat_Allocations allocation
                      WHERE allocation.train_class_seat_id =
                            Train_Class_Seats.train_class_seat_id
                  )
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, trainClassSeatId);

            return statement.executeUpdate() == 1;
        }
    }

    // Convert a database row into a TrainClassSeat object.
    private TrainClassSeat mapTrainClassSeat(ResultSet resultSet)
            throws SQLException {

        return new TrainClassSeat(
                resultSet.getInt("train_class_seat_id"),
                resultSet.getInt("train_class_id"),
                resultSet.getString("seat_number"));
    }
}
