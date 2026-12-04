
package com.reservation.repository;

import com.reservation.database.DatabaseConnection;
import com.reservation.model.Reservation;
import com.reservation.model.ReservationPassenger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ReservationRepository {

    public boolean createReservation(
            Reservation reservation,
            List<ReservationPassenger> passengers) throws SQLException {

        if (reservation == null || passengers == null || passengers.isEmpty()) {
            throw new IllegalArgumentException("Reservation and passengers are required.");
        }

        if (reservation.getScheduleClassId() <= 0) {
            throw new IllegalArgumentException("A valid schedule class is required.");
        }

        if (passengers.size() != reservation.getPassengerCount()) {
            throw new IllegalArgumentException("Passenger count does not match reservation.");
        }

        String reservationSql = """
                INSERT INTO Reservations
                (pnr, user_id, schedule_class_id, booking_date,
                 passenger_count, total_fare, status)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;

        String passengerSql = """
                INSERT INTO Reservation_Passengers
                (reservation_id, schedule_class_id, passenger_name,
                 date_of_birth, gender, seat_number)
                VALUES (?, ?, ?, ?, ?, ?)
                """;

        String seatUpdateSql = """
                UPDATE Train_Schedule_Classes
                SET available_seats = available_seats - ?
                WHERE schedule_class_id = ?
                AND available_seats >= ?
                """;

        try (Connection connection = DatabaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {
                int reservationId;

                try (PreparedStatement statement = connection.prepareStatement(
                        reservationSql,
                        PreparedStatement.RETURN_GENERATED_KEYS)) {

                    statement.setString(1, reservation.getPnr());
                    statement.setInt(2, reservation.getUserId());
                    statement.setInt(3, reservation.getScheduleClassId());
                    statement.setString(4, reservation.getBookingDate());
                    statement.setInt(5, reservation.getPassengerCount());
                    statement.setInt(6, reservation.getTotalFare());
                    statement.setString(7, "BOOKED");

                    statement.executeUpdate();

                    try (ResultSet generatedKeys = statement.getGeneratedKeys()) {
                        if (!generatedKeys.next()) {
                            throw new SQLException("Failed to create reservation.");
                        }

                        reservationId = generatedKeys.getInt(1);
                    }
                }

                try (PreparedStatement statement = connection.prepareStatement(seatUpdateSql)) {

                    statement.setInt(1, reservation.getPassengerCount());
                    statement.setInt(2, reservation.getScheduleClassId());
                    statement.setInt(3, reservation.getPassengerCount());

                    int updatedRows = statement.executeUpdate();

                    if (updatedRows == 0) {
                        throw new SQLException("Not enough available seats.");
                    }
                }

                try (PreparedStatement statement = connection.prepareStatement(passengerSql)) {

                    for (ReservationPassenger passenger : passengers) {
                        statement.setInt(1, reservationId);
                        statement.setInt(2, reservation.getScheduleClassId());
                        statement.setString(3, passenger.getPassengerName());
                        statement.setString(4, passenger.getDateOfBirth());
                        statement.setString(5, passenger.getGender());
                        statement.setString(6, passenger.getSeatNumber());

                        statement.addBatch();
                    }

                    statement.executeBatch();
                }

                connection.commit();
                return true;

            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;

            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    // Cancels a user's reservation and restores its available seats.
    public boolean cancelReservation(int reservationId, int userId)
            throws SQLException {

        if (reservationId <= 0 || userId <= 0) {
            throw new IllegalArgumentException(
                    "Valid reservation and user IDs are required.");
        }

        String findReservationSql = """
                SELECT schedule_class_id, passenger_count
                FROM Reservations
                WHERE reservation_id = ?
                  AND user_id = ?
                  AND status = 'BOOKED'
                """;

        String cancelReservationSql = """
                UPDATE Reservations
                SET status = 'CANCELLED'
                WHERE reservation_id = ?
                  AND user_id = ?
                  AND status = 'BOOKED'
                """;

        String restoreSeatsSql = """
                UPDATE Train_Schedule_Classes
                SET available_seats = available_seats + ?
                WHERE schedule_class_id = ?
                  AND available_seats + ? <= total_seats
                """;

        try (Connection connection = DatabaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {
                int scheduleClassId;
                int passengerCount;

                // Verify ownership and retrieve the reservation details.
                try (PreparedStatement statement = connection.prepareStatement(
                        findReservationSql)) {

                    statement.setInt(1, reservationId);
                    statement.setInt(2, userId);

                    try (ResultSet resultSet = statement.executeQuery()) {

                        if (!resultSet.next()) {
                            connection.rollback();
                            return false;
                        }

                        scheduleClassId = resultSet.getInt("schedule_class_id");
                        passengerCount = resultSet.getInt("passenger_count");
                    }
                }

                // Cancel only if the reservation is still BOOKED.
                try (PreparedStatement statement = connection.prepareStatement(
                        cancelReservationSql)) {

                    statement.setInt(1, reservationId);
                    statement.setInt(2, userId);

                    if (statement.executeUpdate() != 1) {
                        connection.rollback();
                        return false;
                    }
                }

                // Restore the seats without exceeding the class capacity.
                try (PreparedStatement statement = connection.prepareStatement(
                        restoreSeatsSql)) {

                    statement.setInt(1, passengerCount);
                    statement.setInt(2, scheduleClassId);
                    statement.setInt(3, passengerCount);

                    if (statement.executeUpdate() != 1) {
                        throw new SQLException(
                                "Could not restore the available seats. "
                                        + "The cancellation has been rolled back.");
                    }
                }

                connection.commit();
                return true;

            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;

            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    // Retrieves all reservations for admin use.
    public List<Reservation> getAllReservations() throws SQLException {

        List<Reservation> reservations = new ArrayList<>();

        String sql = """
                SELECT
                    r.reservation_id,
                    r.pnr,
                    r.user_id,
                    sc.schedule_id AS schedule_id,
                    r.schedule_class_id,
                    u.full_name AS passenger_name,
                    t.train_number,
                    t.train_name,
                    sc.class_type,
                    t.source,
                    t.destination,
                    ts.journey_date,
                    ts.departure_time,
                    ts.arrival_time,
                    r.booking_date,
                    r.passenger_count,
                    r.total_fare,
                    r.status
                FROM Reservations r
                INNER JOIN Users u
                    ON r.user_id = u.user_id
                INNER JOIN Train_Schedule_Classes sc
                    ON r.schedule_class_id = sc.schedule_class_id
                INNER JOIN Train_Schedules ts
                    ON sc.schedule_id = ts.schedule_id
                INNER JOIN Trains t
                    ON ts.train_id = t.train_id
                ORDER BY r.reservation_id DESC
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                reservations.add(mapReservation(resultSet));
            }
        }

        return reservations;
    }

    // Retrieves reservations belonging only to the specified user.
    public List<Reservation> getReservationsByUserId(int userId) throws SQLException {

        if (userId <= 0) {
            throw new IllegalArgumentException("A valid user ID is required.");
        }

        List<Reservation> reservations = new ArrayList<>();

        String sql = """
                SELECT
                    r.reservation_id,
                    r.pnr,
                    r.user_id,
                    sc.schedule_id AS schedule_id,
                    r.schedule_class_id,
                    u.full_name AS passenger_name,
                    t.train_number,
                    t.train_name,
                    sc.class_type,
                    t.source,
                    t.destination,
                    ts.journey_date,
                    ts.departure_time,
                    ts.arrival_time,
                    r.booking_date,
                    r.passenger_count,
                    r.total_fare,
                    r.status
                FROM Reservations r
                INNER JOIN Users u
                    ON r.user_id = u.user_id
                INNER JOIN Train_Schedule_Classes sc
                    ON r.schedule_class_id = sc.schedule_class_id
                INNER JOIN Train_Schedules ts
                    ON sc.schedule_id = ts.schedule_id
                INNER JOIN Trains t
                    ON ts.train_id = t.train_id
                WHERE r.user_id = ?
                ORDER BY r.reservation_id DESC
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, userId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    reservations.add(mapReservation(resultSet));
                }
            }
        }

        return reservations;
    }

    // Retrieves all passenger details for a particular reservation.
    public List<ReservationPassenger> getPassengersByReservationId(
            int reservationId) throws SQLException {

        if (reservationId <= 0) {
            throw new IllegalArgumentException("A valid reservation ID is required.");
        }

        List<ReservationPassenger> passengers = new ArrayList<>();

        String sql = """
                SELECT
                    rp.passenger_id,
                    rp.reservation_id,
                    sc.schedule_id,
                    rp.schedule_class_id,
                    rp.passenger_name,
                    rp.date_of_birth,
                    rp.gender,
                    rp.seat_number
                FROM Reservation_Passengers rp
                INNER JOIN Train_Schedule_Classes sc
                    ON rp.schedule_class_id = sc.schedule_class_id
                WHERE rp.reservation_id = ?
                ORDER BY rp.passenger_id
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, reservationId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    ReservationPassenger passenger = new ReservationPassenger(
                            resultSet.getInt("passenger_id"),
                            resultSet.getInt("reservation_id"),
                            resultSet.getInt("schedule_id"),
                            resultSet.getInt("schedule_class_id"),
                            resultSet.getString("passenger_name"),
                            resultSet.getString("date_of_birth"),
                            resultSet.getString("gender"),
                            resultSet.getString("seat_number"));

                    passengers.add(passenger);
                }
            }
        }

        return passengers;
    }

    // Maps a reservation database row to the Reservation model.
    private Reservation mapReservation(ResultSet resultSet) throws SQLException {

        return new Reservation(
                resultSet.getInt("reservation_id"),
                resultSet.getString("pnr"),
                resultSet.getInt("user_id"),
                resultSet.getInt("schedule_id"),
                resultSet.getInt("schedule_class_id"),
                resultSet.getString("passenger_name"),
                resultSet.getString("train_number"),
                resultSet.getString("train_name"),
                resultSet.getString("class_type"),
                resultSet.getString("source"),
                resultSet.getString("destination"),
                resultSet.getString("journey_date"),
                resultSet.getString("departure_time"),
                resultSet.getString("arrival_time"),
                resultSet.getString("booking_date"),
                resultSet.getInt("passenger_count"),
                resultSet.getInt("total_fare"),
                resultSet.getString("status"));
    }
}
