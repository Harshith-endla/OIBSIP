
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

    // Creates a reservation, saves its passengers and allocates seats.
    // All operations are committed together or rolled back together.
    public boolean createReservation(
            Reservation reservation,
            List<ReservationPassenger> passengers) throws SQLException {

        if (reservation == null || passengers == null || passengers.isEmpty()) {
            throw new IllegalArgumentException(
                    "Reservation and passengers are required.");
        }

        if (reservation.getUserId() <= 0
                || reservation.getScheduleId() <= 0
                || reservation.getTrainClassId() <= 0
                || reservation.getBoardingStationId() <= 0
                || reservation.getDestinationStationId() <= 0
                || reservation.getDistanceKm() <= 0) {
            throw new IllegalArgumentException(
                    "Valid reservation details are required.");
        }

        if (passengers.size() != reservation.getPassengerCount()) {
            throw new IllegalArgumentException(
                    "Passenger count does not match reservation.");
        }

        String reservationSql = """
                INSERT INTO Reservations
                (pnr, user_id, schedule_id, train_class_id,
                 boarding_station_id, destination_station_id,
                 booking_date, passenger_count, distance_km,
                 total_fare_paise, status)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

        String passengerSql = """
                INSERT INTO Reservation_Passengers
                (reservation_id, passenger_name, date_of_birth, gender)
                VALUES (?, ?, ?, ?)
                """;

        String allocationSql = """
                INSERT INTO Reservation_Seat_Allocations
                (passenger_id, schedule_id, train_class_seat_id,
                 boarding_sequence, destination_sequence)
                VALUES (?, ?, ?, ?, ?)
                """;

        try (Connection connection = DatabaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {
                // Confirm that the selected class belongs to the selected train.
                validateScheduleAndClass(
                        connection,
                        reservation.getScheduleId(),
                        reservation.getTrainClassId());

                // Find the boarding and destination positions on this schedule.
                int boardingSequence = getStopSequence(
                        connection,
                        reservation.getScheduleId(),
                        reservation.getBoardingStationId());

                int destinationSequence = getStopSequence(
                        connection,
                        reservation.getScheduleId(),
                        reservation.getDestinationStationId());

                if (destinationSequence <= boardingSequence) {
                    throw new SQLException(
                            "Destination must be after the boarding station.");
                }

                int reservationId;

                // Insert the main reservation record.
                try (PreparedStatement statement = connection.prepareStatement(
                        reservationSql,
                        PreparedStatement.RETURN_GENERATED_KEYS)) {

                    statement.setString(1, reservation.getPnr());
                    statement.setInt(2, reservation.getUserId());
                    statement.setInt(3, reservation.getScheduleId());
                    statement.setInt(4, reservation.getTrainClassId());
                    statement.setInt(5, reservation.getBoardingStationId());
                    statement.setInt(6, reservation.getDestinationStationId());
                    statement.setString(7, reservation.getBookingDate());
                    statement.setInt(8, reservation.getPassengerCount());
                    statement.setInt(9, reservation.getDistanceKm());
                    statement.setLong(10, reservation.getTotalFarePaise());
                    statement.setString(11, "BOOKED");

                    statement.executeUpdate();

                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException(
                                    "Failed to create the reservation.");
                        }

                        reservationId = keys.getInt(1);
                    }
                }

                // Insert each passenger and allocate one suitable physical seat.
                for (ReservationPassenger passenger : passengers) {

                    int passengerId;

                    try (PreparedStatement statement = connection.prepareStatement(
                            passengerSql,
                            PreparedStatement.RETURN_GENERATED_KEYS)) {

                        statement.setInt(1, reservationId);
                        statement.setString(2, passenger.getPassengerName());
                        statement.setString(3, passenger.getDateOfBirth());
                        statement.setString(4, passenger.getGender());

                        statement.executeUpdate();

                        try (ResultSet keys = statement.getGeneratedKeys()) {
                            if (!keys.next()) {
                                throw new SQLException(
                                        "Failed to save passenger details.");
                            }

                            passengerId = keys.getInt(1);
                        }
                    }

                    int seatId = findAvailableSeat(
                            connection,
                            reservation.getTrainClassId(),
                            reservation.getScheduleId(),
                            boardingSequence,
                            destinationSequence);

                    if (seatId <= 0) {
                        throw new SQLException(
                                "Not enough seats are available for "
                                        + "the selected journey segment.");
                    }

                    try (PreparedStatement statement = connection.prepareStatement(allocationSql)) {

                        statement.setInt(1, passengerId);
                        statement.setInt(2, reservation.getScheduleId());
                        statement.setInt(3, seatId);
                        statement.setInt(4, boardingSequence);
                        statement.setInt(5, destinationSequence);

                        statement.executeUpdate();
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

    // Confirms that the selected class belongs to the train in the schedule.
    private void validateScheduleAndClass(
            Connection connection,
            int scheduleId,
            int trainClassId) throws SQLException {

        String sql = """
                SELECT 1
                FROM Train_Schedules ts
                INNER JOIN Train_Classes tc
                    ON ts.train_id = tc.train_id
                WHERE ts.schedule_id = ?
                  AND tc.train_class_id = ?
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, scheduleId);
            statement.setInt(2, trainClassId);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    throw new SQLException(
                            "The selected class does not belong "
                                    + "to the selected train schedule.");
                }
            }
        }
    }

    // Gets a station's sequence number within a particular schedule.
    private int getStopSequence(
            Connection connection,
            int scheduleId,
            int stationId) throws SQLException {

        String sql = """
                SELECT stop_sequence
                FROM Schedule_Stops
                WHERE schedule_id = ?
                  AND station_id = ?
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, scheduleId);
            statement.setInt(2, stationId);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    throw new SQLException(
                            "The selected station is not part "
                                    + "of this train schedule.");
                }

                return resultSet.getInt("stop_sequence");
            }
        }
    }

    // Finds a seat that is not already allocated on an overlapping segment.
    private int findAvailableSeat(
            Connection connection,
            int trainClassId,
            int scheduleId,
            int boardingSequence,
            int destinationSequence) throws SQLException {

        String sql = """
                SELECT tcs.train_class_seat_id
                FROM Train_Class_Seats tcs
                WHERE tcs.train_class_id = ?
                  AND NOT EXISTS (
                      SELECT 1
                      FROM Reservation_Seat_Allocations rsa
                      INNER JOIN Reservation_Passengers rp
                          ON rsa.passenger_id = rp.passenger_id
                      INNER JOIN Reservations r
                          ON rp.reservation_id = r.reservation_id
                      WHERE rsa.schedule_id = ?
                        AND rsa.train_class_seat_id =
                            tcs.train_class_seat_id
                        AND r.status = 'BOOKED'
                        AND rsa.boarding_sequence < ?
                        AND rsa.destination_sequence > ?
                  )
                ORDER BY CAST(tcs.seat_number AS INTEGER),
                         tcs.seat_number
                LIMIT 1
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, trainClassId);
            statement.setInt(2, scheduleId);
            statement.setInt(3, destinationSequence);
            statement.setInt(4, boardingSequence);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return resultSet.getInt("train_class_seat_id");
                }
            }
        }

        return 0;
    }

    // Cancels a user's reservation and releases its allocated seats.
    public boolean cancelReservation(int reservationId, int userId)
            throws SQLException {

        if (reservationId <= 0 || userId <= 0) {
            throw new IllegalArgumentException(
                    "Valid reservation and user IDs are required.");
        }

        String cancelSql = """
                UPDATE Reservations
                SET status = 'CANCELLED'
                WHERE reservation_id = ?
                  AND user_id = ?
                  AND status = 'BOOKED'
                """;

        String releaseSeatsSql = """
                DELETE FROM Reservation_Seat_Allocations
                WHERE passenger_id IN (
                    SELECT passenger_id
                    FROM Reservation_Passengers
                    WHERE reservation_id = ?
                )
                """;

        try (Connection connection = DatabaseConnection.getConnection()) {

            connection.setAutoCommit(false);

            try {
                int updatedRows;

                try (PreparedStatement statement = connection.prepareStatement(cancelSql)) {

                    statement.setInt(1, reservationId);
                    statement.setInt(2, userId);

                    updatedRows = statement.executeUpdate();
                }

                if (updatedRows != 1) {
                    connection.rollback();
                    return false;
                }

                try (PreparedStatement statement = connection.prepareStatement(releaseSeatsSql)) {

                    statement.setInt(1, reservationId);
                    statement.executeUpdate();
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
                    r.schedule_id,
                    r.train_class_id,
                    r.boarding_station_id,
                    r.destination_station_id,
                    r.booking_date,
                    r.passenger_count,
                    r.distance_km,
                    r.total_fare_paise,
                    r.status,
                    (
                        SELECT GROUP_CONCAT(rp.passenger_name, ', ')
                        FROM Reservation_Passengers rp
                        WHERE rp.reservation_id = r.reservation_id
                    ) AS passenger_name,
                    t.train_number,
                    t.train_name,
                    tc.class_type,
                    boarding_station.station_name AS source,
                    destination_station.station_name AS destination,
                    ts.service_date AS journey_date,
                    COALESCE(
                        substr(boarding_stop.departure_datetime, 12, 5),
                        substr(boarding_stop.arrival_datetime, 12, 5)
                    ) AS departure_time,
                    COALESCE(
                        substr(destination_stop.arrival_datetime, 12, 5),
                        substr(destination_stop.departure_datetime, 12, 5)
                    ) AS arrival_time
                FROM Reservations r
                INNER JOIN Train_Schedules ts
                    ON r.schedule_id = ts.schedule_id
                INNER JOIN Trains t
                    ON ts.train_id = t.train_id
                INNER JOIN Train_Classes tc
                    ON r.train_class_id = tc.train_class_id
                INNER JOIN Stations boarding_station
                    ON r.boarding_station_id = boarding_station.station_id
                INNER JOIN Stations destination_station
                    ON r.destination_station_id = destination_station.station_id
                INNER JOIN Schedule_Stops boarding_stop
                    ON r.schedule_id = boarding_stop.schedule_id
                   AND r.boarding_station_id = boarding_stop.station_id
                INNER JOIN Schedule_Stops destination_stop
                    ON r.schedule_id = destination_stop.schedule_id
                   AND r.destination_station_id = destination_stop.station_id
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

    // Retrieves reservations belonging to the specified user.
    public List<Reservation> getReservationsByUserId(int userId)
            throws SQLException {

        if (userId <= 0) {
            throw new IllegalArgumentException(
                    "A valid user ID is required.");
        }

        List<Reservation> reservations = new ArrayList<>();

        String sql = """
                SELECT
                    r.reservation_id,
                    r.pnr,
                    r.user_id,
                    r.schedule_id,
                    r.train_class_id,
                    r.boarding_station_id,
                    r.destination_station_id,
                    r.booking_date,
                    r.passenger_count,
                    r.distance_km,
                    r.total_fare_paise,
                    r.status,
                    (
                        SELECT GROUP_CONCAT(rp.passenger_name, ', ')
                        FROM Reservation_Passengers rp
                        WHERE rp.reservation_id = r.reservation_id
                    ) AS passenger_name,
                    t.train_number,
                    t.train_name,
                    tc.class_type,
                    boarding_station.station_name AS source,
                    destination_station.station_name AS destination,
                    ts.service_date AS journey_date,
                    COALESCE(
                        substr(boarding_stop.departure_datetime, 12, 5),
                        substr(boarding_stop.arrival_datetime, 12, 5)
                    ) AS departure_time,
                    COALESCE(
                        substr(destination_stop.arrival_datetime, 12, 5),
                        substr(destination_stop.departure_datetime, 12, 5)
                    ) AS arrival_time
                FROM Reservations r
                INNER JOIN Train_Schedules ts
                    ON r.schedule_id = ts.schedule_id
                INNER JOIN Trains t
                    ON ts.train_id = t.train_id
                INNER JOIN Train_Classes tc
                    ON r.train_class_id = tc.train_class_id
                INNER JOIN Stations boarding_station
                    ON r.boarding_station_id = boarding_station.station_id
                INNER JOIN Stations destination_station
                    ON r.destination_station_id = destination_station.station_id
                INNER JOIN Schedule_Stops boarding_stop
                    ON r.schedule_id = boarding_stop.schedule_id
                   AND r.boarding_station_id = boarding_stop.station_id
                INNER JOIN Schedule_Stops destination_stop
                    ON r.schedule_id = destination_stop.schedule_id
                   AND r.destination_station_id = destination_stop.station_id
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

    // Retrieves passenger details, including the allocated seat number.
    public List<ReservationPassenger> getPassengersByReservationId(
            int reservationId) throws SQLException {

        if (reservationId <= 0) {
            throw new IllegalArgumentException(
                    "A valid reservation ID is required.");
        }

        List<ReservationPassenger> passengers = new ArrayList<>();

        String sql = """
                SELECT
                    rp.passenger_id,
                    rp.reservation_id,
                    r.schedule_id,
                    r.train_class_id,
                    rp.passenger_name,
                    rp.date_of_birth,
                    rp.gender,
                    tcs.seat_number
                FROM Reservation_Passengers rp
                INNER JOIN Reservations r
                    ON rp.reservation_id = r.reservation_id
                LEFT JOIN Reservation_Seat_Allocations rsa
                    ON rp.passenger_id = rsa.passenger_id
                   AND rsa.schedule_id = r.schedule_id
                LEFT JOIN Train_Class_Seats tcs
                    ON rsa.train_class_seat_id = tcs.train_class_seat_id
                WHERE rp.reservation_id = ?
                ORDER BY rp.passenger_id
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, reservationId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {

                    // The current passenger model still uses the old
                    // scheduleClassId field. It receives train_class_id
                    // until that model is migrated in a later step.
                    ReservationPassenger passenger = new ReservationPassenger(
                            resultSet.getInt("passenger_id"),
                            resultSet.getInt("reservation_id"),
                            resultSet.getInt("schedule_id"),
                            resultSet.getInt("train_class_id"),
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
    private Reservation mapReservation(ResultSet resultSet)
            throws SQLException {

        return new Reservation(
                resultSet.getInt("reservation_id"),
                resultSet.getString("pnr"),
                resultSet.getInt("user_id"),
                resultSet.getInt("schedule_id"),
                resultSet.getInt("train_class_id"),
                resultSet.getInt("boarding_station_id"),
                resultSet.getInt("destination_station_id"),
                resultSet.getString("booking_date"),
                resultSet.getInt("passenger_count"),
                resultSet.getInt("distance_km"),
                resultSet.getLong("total_fare_paise"),
                resultSet.getString("status"),
                resultSet.getString("passenger_name"),
                resultSet.getString("train_number"),
                resultSet.getString("train_name"),
                resultSet.getString("class_type"),
                resultSet.getString("source"),
                resultSet.getString("destination"),
                resultSet.getString("journey_date"),
                resultSet.getString("departure_time"),
                resultSet.getString("arrival_time"));
    }
}
