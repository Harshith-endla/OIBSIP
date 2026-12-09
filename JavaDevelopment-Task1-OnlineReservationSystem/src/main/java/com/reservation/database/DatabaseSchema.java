
package com.reservation.database;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseSchema {

    private static final String CLASS_TYPE_CHECK = "'1A', '2A', '3A', '3E', 'SL', 'CC', "
            + "'EC', '2S', 'FC', 'EA', 'EV', 'VS'";

    private DatabaseSchema() {
        // Utility class.
    }

    // Creates tables using the application's database connection.
    public static void createTables() throws SQLException {

        try (Connection connection = DatabaseConnection.getConnection()) {
            createTables(connection);
        }
    }

    // Creates tables using a connection supplied by the caller.
    public static void createTables(Connection connection)
            throws SQLException {

        try (Statement statement = connection.createStatement()) {

            statement.execute("PRAGMA foreign_keys = ON");

            createUserAndTrainTables(statement);
            createRouteTables(statement);
            createScheduleTables(statement);
            createReservationTables(statement);
            createTriggers(statement);
            createAdditionalTriggers(statement);
        }
    }

    private static void createUserAndTrainTables(Statement statement)
            throws SQLException {

        // Stores registered users and administrators with their login credentials and
        // roles.
        statement.execute("""
                CREATE TABLE IF NOT EXISTS Users (
                    user_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    full_name TEXT NOT NULL,
                    email TEXT NOT NULL UNIQUE,
                    phone TEXT NOT NULL,
                    password_hash TEXT NOT NULL,
                    role TEXT NOT NULL DEFAULT 'USER'
                        CHECK (role IN ('ADMIN', 'USER'))
                )
                """);

        // Stores the basic identity and details of each train.
        statement.execute("""
                CREATE TABLE IF NOT EXISTS Trains (
                    train_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    train_number TEXT NOT NULL UNIQUE,
                    train_name TEXT NOT NULL
                )
                """);

        // Defines the travel classes, seat capacity and fare rate available on each
        // train.
        statement.execute("""
                CREATE TABLE IF NOT EXISTS Train_Classes (
                    train_class_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    train_id INTEGER NOT NULL,
                    class_type TEXT NOT NULL
                        CHECK (class_type IN (%s)),
                    total_seats INTEGER NOT NULL
                        CHECK (total_seats > 0),
                    fare_per_km_paise INTEGER NOT NULL
                        CHECK (fare_per_km_paise >= 0),

                    UNIQUE (train_id, class_type),
                    UNIQUE (train_class_id, train_id),

                    FOREIGN KEY (train_id)
                        REFERENCES Trains(train_id)
                        ON DELETE CASCADE
                )
                """.formatted(CLASS_TYPE_CHECK));

        // Stores the individual physical seats configured for each train class.
        statement.execute("""
                CREATE TABLE IF NOT EXISTS Train_Class_Seats (
                    train_class_seat_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    train_class_id INTEGER NOT NULL,
                    seat_number TEXT NOT NULL,

                    UNIQUE (train_class_id, seat_number),
                    UNIQUE (train_class_seat_id, train_class_id),

                    FOREIGN KEY (train_class_id)
                        REFERENCES Train_Classes(train_class_id)
                        ON DELETE CASCADE
                )
                """);
    }

    private static void createRouteTables(Statement statement)
            throws SQLException {

        // Stores railway station codes and station names.
        statement.execute("""
                CREATE TABLE IF NOT EXISTS Stations (
                    station_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    station_code TEXT NOT NULL UNIQUE,
                    station_name TEXT NOT NULL
                )
                """);

        // Defines the ordered stations and distances along each train's fixed route.
        statement.execute("""
                CREATE TABLE IF NOT EXISTS Train_Route_Stations (
                    train_route_station_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    train_id INTEGER NOT NULL,
                    station_id INTEGER NOT NULL,
                    stop_sequence INTEGER NOT NULL
                        CHECK (stop_sequence > 0),
                    distance_from_start_km INTEGER NOT NULL
                        CHECK (distance_from_start_km >= 0),

                    UNIQUE (train_id, station_id),
                    UNIQUE (train_id, stop_sequence),

                    FOREIGN KEY (train_id)
                        REFERENCES Trains(train_id)
                        ON DELETE CASCADE,

                    FOREIGN KEY (station_id)
                        REFERENCES Stations(station_id)
                )
                """);
    }

    private static void createScheduleTables(Statement statement)
            throws SQLException {

        // Stores individual train journeys, including service date, direction and
        // departure date-time.
        statement.execute("""
                CREATE TABLE IF NOT EXISTS Train_Schedules (
                    schedule_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    train_id INTEGER NOT NULL,
                    service_date TEXT NOT NULL,
                    direction TEXT NOT NULL
                        CHECK (direction IN ('OUTBOUND', 'RETURN')),
                    departure_datetime TEXT NOT NULL,
                    return_of_schedule_id INTEGER,

                    UNIQUE (train_id, service_date, direction),

                    CHECK (
                        (direction = 'OUTBOUND'
                            AND return_of_schedule_id IS NULL)
                        OR
                        (direction = 'RETURN'
                            AND return_of_schedule_id IS NOT NULL)
                    ),

                    FOREIGN KEY (train_id)
                        REFERENCES Trains(train_id),

                    FOREIGN KEY (return_of_schedule_id)
                        REFERENCES Train_Schedules(schedule_id)
                )
                """);

        // Migrate existing databases that were created before
        // return_of_schedule_id was added to Train_Schedules.
        ensureReturnOfScheduleIdColumn(statement);

        statement.execute("""
                CREATE UNIQUE INDEX IF NOT EXISTS
                    idx_unique_return_schedule
                ON Train_Schedules(return_of_schedule_id)
                WHERE return_of_schedule_id IS NOT NULL
                """);

        // Stores the station sequence and arrival/departure date-times for each
        // scheduled journey.
        statement.execute("""
                CREATE TABLE IF NOT EXISTS Schedule_Stops (
                    schedule_stop_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    schedule_id INTEGER NOT NULL,
                    station_id INTEGER NOT NULL,
                    stop_sequence INTEGER NOT NULL
                        CHECK (stop_sequence > 0),
                    arrival_datetime TEXT,
                    departure_datetime TEXT,

                    UNIQUE (schedule_id, station_id),
                    UNIQUE (schedule_id, stop_sequence),

                    FOREIGN KEY (schedule_id)
                        REFERENCES Train_Schedules(schedule_id)
                        ON DELETE CASCADE,

                    FOREIGN KEY (station_id)
                        REFERENCES Stations(station_id)
                )
                """);
    }

    // Adds return_of_schedule_id to older databases when it is missing.
    private static void ensureReturnOfScheduleIdColumn(Statement statement)
            throws SQLException {

        boolean columnExists = false;

        try (ResultSet resultSet = statement.executeQuery(
                "PRAGMA table_info(Train_Schedules)")) {

            while (resultSet.next()) {

                if ("return_of_schedule_id".equalsIgnoreCase(
                        resultSet.getString("name"))) {

                    columnExists = true;
                    break;
                }
            }
        }

        if (!columnExists) {

            statement.execute("""
                    ALTER TABLE Train_Schedules
                    ADD COLUMN return_of_schedule_id INTEGER
                        REFERENCES Train_Schedules(schedule_id)
                    """);
        }
    }

    private static void createReservationTables(Statement statement)
            throws SQLException {

        // Stores ticket bookings, selected journey details, passenger count and total
        // fare.
        statement.execute("""
                CREATE TABLE IF NOT EXISTS Reservations (
                    reservation_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    pnr TEXT NOT NULL UNIQUE,
                    user_id INTEGER NOT NULL,
                    schedule_id INTEGER NOT NULL,
                    train_class_id INTEGER NOT NULL,
                    boarding_station_id INTEGER NOT NULL,
                    destination_station_id INTEGER NOT NULL,
                    booking_date TEXT NOT NULL,
                    passenger_count INTEGER NOT NULL
                        CHECK (passenger_count BETWEEN 1 AND 7),
                    distance_km INTEGER NOT NULL
                        CHECK (distance_km > 0),
                    total_fare_paise INTEGER NOT NULL
                        CHECK (total_fare_paise >= 0),
                    status TEXT NOT NULL DEFAULT 'BOOKED'
                        CHECK (status IN ('BOOKED', 'CANCELLED')),

                    FOREIGN KEY (user_id)
                        REFERENCES Users(user_id),

                    FOREIGN KEY (schedule_id)
                        REFERENCES Train_Schedules(schedule_id),

                    FOREIGN KEY (train_class_id)
                        REFERENCES Train_Classes(train_class_id),

                    FOREIGN KEY (boarding_station_id)
                        REFERENCES Stations(station_id),

                    FOREIGN KEY (destination_station_id)
                        REFERENCES Stations(station_id)
                )
                """);

        // Stores the personal travel details of passengers included in each
        // reservation.
        statement.execute("""
                CREATE TABLE IF NOT EXISTS Reservation_Passengers (
                    passenger_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    reservation_id INTEGER NOT NULL,
                    passenger_name TEXT NOT NULL,
                    date_of_birth TEXT NOT NULL,
                    gender TEXT NOT NULL
                        CHECK (gender IN ('MALE', 'FEMALE', 'OTHER')),

                    FOREIGN KEY (reservation_id)
                        REFERENCES Reservations(reservation_id)
                        ON DELETE CASCADE
                )
                """);

        // Maps passengers to physical seats for their selected journey segments.
        statement.execute("""
                CREATE TABLE IF NOT EXISTS Reservation_Seat_Allocations (
                    allocation_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    passenger_id INTEGER NOT NULL,
                    schedule_id INTEGER NOT NULL,
                    train_class_seat_id INTEGER NOT NULL,
                    boarding_sequence INTEGER NOT NULL
                        CHECK (boarding_sequence > 0),
                    destination_sequence INTEGER NOT NULL
                        CHECK (destination_sequence > boarding_sequence),

                    UNIQUE (passenger_id, schedule_id),

                    FOREIGN KEY (passenger_id)
                        REFERENCES Reservation_Passengers(passenger_id)
                        ON DELETE CASCADE,

                    FOREIGN KEY (schedule_id)
                        REFERENCES Train_Schedules(schedule_id),

                    FOREIGN KEY (train_class_seat_id)
                        REFERENCES Train_Class_Seats(train_class_seat_id)
                )
                """);
    }

    private static void createTriggers(Statement statement)
            throws SQLException {

        // The first station on a train's route must have distance zero.
        statement.execute("""
                CREATE TRIGGER IF NOT EXISTS
                    trg_route_first_station_distance
                BEFORE INSERT ON Train_Route_Stations
                WHEN NEW.stop_sequence = 1
                    AND NEW.distance_from_start_km <> 0
                BEGIN
                    SELECT RAISE(
                        ABORT,
                        'The first route station must have distance zero.'
                    );
                END
                """);

        // Route distances must increase with station sequence.
        statement.execute("""
                CREATE TRIGGER IF NOT EXISTS
                    trg_route_distance_insert
                BEFORE INSERT ON Train_Route_Stations
                WHEN EXISTS (
                    SELECT 1
                    FROM Train_Route_Stations existing
                    WHERE existing.train_id = NEW.train_id
                      AND (
                          (existing.stop_sequence < NEW.stop_sequence
                           AND existing.distance_from_start_km
                               >= NEW.distance_from_start_km)
                          OR
                          (existing.stop_sequence > NEW.stop_sequence
                           AND existing.distance_from_start_km
                               <= NEW.distance_from_start_km)
                      )
                )
                BEGIN
                    SELECT RAISE(
                        ABORT,
                        'Route distances must increase with station order.'
                    );
                END
                """);

        // Every scheduled stop must belong to the train's fixed route.
        // Return schedules use the reverse station order.
        statement.execute("""
                CREATE TRIGGER IF NOT EXISTS
                    trg_schedule_stop_route_insert
                BEFORE INSERT ON Schedule_Stops
                WHEN NOT EXISTS (
                    SELECT 1
                    FROM Train_Schedules schedule
                    JOIN Train_Route_Stations route
                      ON route.train_id = schedule.train_id
                     AND route.station_id = NEW.station_id
                    WHERE schedule.schedule_id = NEW.schedule_id
                      AND (
                          (
                              schedule.direction = 'OUTBOUND'
                              AND route.stop_sequence = NEW.stop_sequence
                          )
                          OR
                          (
                              schedule.direction = 'RETURN'
                              AND NEW.stop_sequence = (
                                  SELECT MAX(last_stop.stop_sequence)
                                         - route.stop_sequence + 1
                                  FROM Train_Route_Stations last_stop
                                  WHERE last_stop.train_id = schedule.train_id
                              )
                          )
                      )
                )
                BEGIN
                    SELECT RAISE(
                        ABORT,
                        'Scheduled stop does not match the train route.'
                    );
                END
                """);

        // A return schedule must reference a valid outbound journey.
        // The outbound journey must have a recorded terminal arrival time.
        // The return must depart at least two hours after terminal arrival.
        // Full date-time values support journeys continuing into the next day.

        // Recreate this trigger so updated validation rules apply to
        // databases where the trigger was already created.
        statement.execute(
                "DROP TRIGGER IF EXISTS trg_validate_return_schedule");

        statement.execute("""
                CREATE TRIGGER trg_validate_return_schedule
                BEFORE INSERT ON Train_Schedules
                WHEN NEW.direction = 'RETURN'
                BEGIN
                    SELECT CASE
                        WHEN NOT EXISTS (
                            SELECT 1
                            FROM Train_Schedules outbound
                            WHERE outbound.schedule_id =
                                  NEW.return_of_schedule_id
                              AND outbound.train_id = NEW.train_id
                              AND outbound.direction = 'OUTBOUND'
                        )
                        THEN RAISE(
                            ABORT,
                            'Return schedule must reference the same train outbound journey.'
                        )
                    END;

                    SELECT CASE
                        WHEN NOT EXISTS (
                            SELECT 1
                            FROM Schedule_Stops stop
                            WHERE stop.schedule_id =
                                  NEW.return_of_schedule_id
                              AND stop.stop_sequence = (
                                  SELECT MAX(last_stop.stop_sequence)
                                  FROM Schedule_Stops last_stop
                                  WHERE last_stop.schedule_id =
                                        NEW.return_of_schedule_id
                              )
                              AND stop.arrival_datetime IS NOT NULL
                        )
                        THEN RAISE(
                            ABORT,
                            'Outbound terminal arrival time is required.'
                        )
                    END;

                    SELECT CASE
                        WHEN julianday(NEW.departure_datetime) <
                             julianday((
                                 SELECT stop.arrival_datetime
                                 FROM Schedule_Stops stop
                                 WHERE stop.schedule_id =
                                       NEW.return_of_schedule_id
                                   AND stop.stop_sequence = (
                                       SELECT MAX(last_stop.stop_sequence)
                                       FROM Schedule_Stops last_stop
                                       WHERE last_stop.schedule_id =
                                             NEW.return_of_schedule_id
                                   )
                             ), '+2 hours')
                        THEN RAISE(
                            ABORT,
                            'Return journey must start at least two hours after arrival.'
                        )
                    END;
                END
                """);

        // A reservation's class must belong to its scheduled train.
        // Both selected stations must be on the schedule in travel order.
        statement.execute("""
                CREATE TRIGGER IF NOT EXISTS
                    trg_validate_reservation_insert
                BEFORE INSERT ON Reservations
                BEGIN
                    SELECT CASE
                        WHEN NOT EXISTS (
                            SELECT 1
                            FROM Train_Schedules schedule
                            JOIN Train_Classes train_class
                              ON train_class.train_id = schedule.train_id
                            WHERE schedule.schedule_id = NEW.schedule_id
                              AND train_class.train_class_id =
                                  NEW.train_class_id
                        )
                        THEN RAISE(
                            ABORT,
                            'Selected class does not belong to the scheduled train.'
                        )
                    END;

                    SELECT CASE
                        WHEN NOT EXISTS (
                            SELECT 1
                            FROM Schedule_Stops boarding
                            JOIN Schedule_Stops destination
                              ON destination.schedule_id =
                                 boarding.schedule_id
                            WHERE boarding.schedule_id = NEW.schedule_id
                              AND boarding.station_id =
                                  NEW.boarding_station_id
                              AND destination.station_id =
                                  NEW.destination_station_id
                              AND boarding.stop_sequence <
                                  destination.stop_sequence
                        )
                        THEN RAISE(
                            ABORT,
                            'Invalid boarding or destination station order.'
                        )
                    END;
                END
                """);

        // A passenger seat allocation must match the reservation's
        // schedule, class and selected journey segment.
        statement.execute("""
                CREATE TRIGGER IF NOT EXISTS
                    trg_validate_seat_allocation
                BEFORE INSERT ON Reservation_Seat_Allocations
                BEGIN
                    SELECT CASE
                        WHEN NOT EXISTS (
                            SELECT 1
                            FROM Reservation_Passengers passenger
                            JOIN Reservations reservation
                              ON reservation.reservation_id =
                                 passenger.reservation_id
                            JOIN Train_Class_Seats seat
                              ON seat.train_class_seat_id =
                                 NEW.train_class_seat_id
                            JOIN Schedule_Stops boarding
                              ON boarding.schedule_id = NEW.schedule_id
                             AND boarding.station_id =
                                 reservation.boarding_station_id
                            JOIN Schedule_Stops destination
                              ON destination.schedule_id = NEW.schedule_id
                             AND destination.station_id =
                                 reservation.destination_station_id
                            WHERE passenger.passenger_id = NEW.passenger_id
                              AND reservation.schedule_id = NEW.schedule_id
                              AND reservation.train_class_id =
                                  seat.train_class_id
                              AND reservation.status = 'BOOKED'
                              AND boarding.stop_sequence =
                                  NEW.boarding_sequence
                              AND destination.stop_sequence =
                                  NEW.destination_sequence
                        )
                        THEN RAISE(
                            ABORT,
                            'Seat allocation does not match the reservation.'
                        )
                    END;

                    SELECT CASE
                        WHEN EXISTS (
                            SELECT 1
                            FROM Reservation_Seat_Allocations existing
                            JOIN Reservation_Passengers existing_passenger
                              ON existing_passenger.passenger_id =
                                 existing.passenger_id
                            JOIN Reservations existing_reservation
                              ON existing_reservation.reservation_id =
                                 existing_passenger.reservation_id
                            WHERE existing.schedule_id = NEW.schedule_id
                              AND existing.train_class_seat_id =
                                  NEW.train_class_seat_id
                              AND existing_reservation.status = 'BOOKED'
                              AND existing.boarding_sequence <
                                  NEW.destination_sequence
                              AND existing.destination_sequence >
                                  NEW.boarding_sequence
                        )
                        THEN RAISE(
                            ABORT,
                            'This seat is already allocated for an overlapping journey segment.'
                        )
                    END;
                END
                """);

        // Apply the same seat-allocation protections when an allocation
        // is updated.
        statement.execute("""
                CREATE TRIGGER IF NOT EXISTS
                    trg_validate_seat_allocation_update
                BEFORE UPDATE ON Reservation_Seat_Allocations
                BEGIN
                    SELECT CASE
                        WHEN NOT EXISTS (
                            SELECT 1
                            FROM Reservation_Passengers passenger
                            JOIN Reservations reservation
                              ON reservation.reservation_id =
                                 passenger.reservation_id
                            JOIN Train_Class_Seats seat
                              ON seat.train_class_seat_id =
                                 NEW.train_class_seat_id
                            JOIN Schedule_Stops boarding
                              ON boarding.schedule_id = NEW.schedule_id
                             AND boarding.station_id =
                                 reservation.boarding_station_id
                            JOIN Schedule_Stops destination
                              ON destination.schedule_id = NEW.schedule_id
                             AND destination.station_id =
                                 reservation.destination_station_id
                            WHERE passenger.passenger_id = NEW.passenger_id
                              AND reservation.schedule_id = NEW.schedule_id
                              AND reservation.train_class_id =
                                  seat.train_class_id
                              AND reservation.status = 'BOOKED'
                              AND boarding.stop_sequence =
                                  NEW.boarding_sequence
                              AND destination.stop_sequence =
                                  NEW.destination_sequence
                        )
                        THEN RAISE(
                            ABORT,
                            'Seat allocation does not match the reservation.'
                        )
                    END;

                    SELECT CASE
                        WHEN EXISTS (
                            SELECT 1
                            FROM Reservation_Seat_Allocations existing
                            JOIN Reservation_Passengers existing_passenger
                              ON existing_passenger.passenger_id =
                                 existing.passenger_id
                            JOIN Reservations existing_reservation
                              ON existing_reservation.reservation_id =
                                 existing_passenger.reservation_id
                            WHERE existing.schedule_id = NEW.schedule_id
                              AND existing.train_class_seat_id =
                                  NEW.train_class_seat_id
                              AND existing.allocation_id <>
                                  NEW.allocation_id
                              AND existing_reservation.status = 'BOOKED'
                              AND existing.boarding_sequence <
                                  NEW.destination_sequence
                              AND existing.destination_sequence >
                                  NEW.boarding_sequence
                        )
                        THEN RAISE(
                            ABORT,
                            'This seat is already allocated for an overlapping journey segment.'
                        )
                    END;
                END
                """);
    }

    private static void createAdditionalTriggers(Statement statement)
            throws SQLException {

        /*
         * 1. COMPLETE ROUTE VALIDATION
         *
         * A reservation is permitted only after all stations on the
         * train's fixed route have been added to its schedule.
         */

        statement.execute("""
                CREATE TRIGGER IF NOT EXISTS
                    trg_validate_reservation_route_completeness
                BEFORE INSERT ON Reservations
                BEGIN
                    SELECT CASE
                        WHEN (
                            SELECT COUNT(*)
                            FROM Schedule_Stops stop
                            WHERE stop.schedule_id = NEW.schedule_id
                        ) <> (
                            SELECT COUNT(*)
                            FROM Train_Route_Stations route
                            JOIN Train_Schedules schedule
                              ON schedule.train_id = route.train_id
                            WHERE schedule.schedule_id = NEW.schedule_id
                        )
                        THEN RAISE(
                            ABORT,
                            'The schedule must contain every station on the train route.'
                        )
                    END;

                    SELECT CASE
                        WHEN (
                            SELECT MIN(stop_sequence)
                            FROM Schedule_Stops
                            WHERE schedule_id = NEW.schedule_id
                        ) <> 1
                        OR (
                            SELECT MAX(stop_sequence)
                            FROM Schedule_Stops
                            WHERE schedule_id = NEW.schedule_id
                        ) <> (
                            SELECT COUNT(*)
                            FROM Schedule_Stops
                            WHERE schedule_id = NEW.schedule_id
                        )
                        THEN RAISE(
                            ABORT,
                            'Schedule stop sequence is incomplete.'
                        )
                    END;
                END
                """);

        /*
         * 2. PHYSICAL SEAT CAPACITY VALIDATION
         *
         * The configured number of physical seats must match the
         * total capacity defined for the selected class.
         */

        statement.execute("""
                CREATE TRIGGER IF NOT EXISTS
                    trg_validate_reservation_seat_capacity
                BEFORE INSERT ON Reservations
                BEGIN
                    SELECT CASE
                        WHEN (
                            SELECT COUNT(*)
                            FROM Train_Class_Seats seat
                            WHERE seat.train_class_id =
                                  NEW.train_class_id
                        ) <> (
                            SELECT total_seats
                            FROM Train_Classes
                            WHERE train_class_id = NEW.train_class_id
                        )
                        THEN RAISE(
                            ABORT,
                            'Physical seat configuration does not match the class capacity.'
                        )
                    END;
                END
                """);

        /*
         * 3. FARE AND DISTANCE VALIDATION
         *
         * Distance is calculated from the two selected stations.
         *
         * Total fare:
         * distance in km * fare per km in paise * passenger count.
         */

        statement.execute("""
                CREATE TRIGGER IF NOT EXISTS
                    trg_validate_reservation_fare
                BEFORE INSERT ON Reservations
                BEGIN
                    SELECT CASE
                        WHEN NEW.distance_km <> (
                            SELECT ABS(
                                destination_route.distance_from_start_km
                                - boarding_route.distance_from_start_km
                            )
                            FROM Train_Schedules schedule
                            JOIN Train_Route_Stations boarding_route
                              ON boarding_route.train_id = schedule.train_id
                             AND boarding_route.station_id =
                                 NEW.boarding_station_id
                            JOIN Train_Route_Stations destination_route
                              ON destination_route.train_id = schedule.train_id
                             AND destination_route.station_id =
                                 NEW.destination_station_id
                            WHERE schedule.schedule_id = NEW.schedule_id
                        )
                        THEN RAISE(
                            ABORT,
                            'Reservation distance does not match the selected route segment.'
                        )
                    END;

                    SELECT CASE
                        WHEN NEW.total_fare_paise <> (
                            NEW.distance_km
                            * (
                                SELECT fare_per_km_paise
                                FROM Train_Classes
                                WHERE train_class_id = NEW.train_class_id
                            )
                            * NEW.passenger_count
                        )
                        THEN RAISE(
                            ABORT,
                            'Reservation fare does not match the selected distance and class rate.'
                        )
                    END;
                END
                """);

        /*
         * 4. RESERVATION UPDATE VALIDATION
         *
         * Fare and distance must remain consistent if booking details
         * are updated later.
         */

        statement.execute("""
                CREATE TRIGGER IF NOT EXISTS
                    trg_validate_reservation_update
                BEFORE UPDATE OF
                    schedule_id,
                    train_class_id,
                    boarding_station_id,
                    destination_station_id,
                    passenger_count,
                    distance_km,
                    total_fare_paise
                ON Reservations
                BEGIN
                    SELECT CASE
                        WHEN NOT EXISTS (
                            SELECT 1
                            FROM Train_Schedules schedule
                            JOIN Train_Classes train_class
                              ON train_class.train_id = schedule.train_id
                            JOIN Schedule_Stops boarding
                              ON boarding.schedule_id = schedule.schedule_id
                             AND boarding.station_id =
                                 NEW.boarding_station_id
                            JOIN Schedule_Stops destination
                              ON destination.schedule_id = schedule.schedule_id
                             AND destination.station_id =
                                 NEW.destination_station_id
                            WHERE schedule.schedule_id = NEW.schedule_id
                              AND train_class.train_class_id =
                                  NEW.train_class_id
                              AND boarding.stop_sequence <
                                  destination.stop_sequence
                        )
                        THEN RAISE(
                            ABORT,
                            'Invalid schedule, class or journey stations.'
                        )
                    END;

                    SELECT CASE
                        WHEN NEW.distance_km <> (
                            SELECT ABS(
                                destination_route.distance_from_start_km
                                - boarding_route.distance_from_start_km
                            )
                            FROM Train_Schedules schedule
                            JOIN Train_Route_Stations boarding_route
                              ON boarding_route.train_id = schedule.train_id
                             AND boarding_route.station_id =
                                 NEW.boarding_station_id
                            JOIN Train_Route_Stations destination_route
                              ON destination_route.train_id = schedule.train_id
                             AND destination_route.station_id =
                                 NEW.destination_station_id
                            WHERE schedule.schedule_id = NEW.schedule_id
                        )
                        THEN RAISE(
                            ABORT,
                            'Reservation distance does not match the selected route segment.'
                        )
                    END;

                    SELECT CASE
                        WHEN NEW.total_fare_paise <> (
                            NEW.distance_km
                            * (
                                SELECT fare_per_km_paise
                                FROM Train_Classes
                                WHERE train_class_id = NEW.train_class_id
                            )
                            * NEW.passenger_count
                        )
                        THEN RAISE(
                            ABORT,
                            'Reservation fare does not match the selected distance and class rate.'
                        )
                    END;
                END
                """);

        /*
         * 5. ROUTE CONFIGURATION PROTECTION
         *
         * Once schedules exist, a train's fixed route cannot be changed.
         */

        statement.execute("""
                CREATE TRIGGER IF NOT EXISTS
                    trg_protect_route_insert
                BEFORE INSERT ON Train_Route_Stations
                WHEN EXISTS (
                    SELECT 1
                    FROM Train_Schedules
                    WHERE train_id = NEW.train_id
                )
                BEGIN
                    SELECT RAISE(
                        ABORT,
                        'Train route cannot be changed after schedules have been created.'
                    );
                END
                """);

        statement.execute("""
                CREATE TRIGGER IF NOT EXISTS
                    trg_protect_route_update
                BEFORE UPDATE ON Train_Route_Stations
                WHEN EXISTS (
                    SELECT 1
                    FROM Train_Schedules
                    WHERE train_id = OLD.train_id
                       OR train_id = NEW.train_id
                )
                BEGIN
                    SELECT RAISE(
                        ABORT,
                        'Train route cannot be changed after schedules have been created.'
                    );
                END
                """);

        statement.execute("""
                CREATE TRIGGER IF NOT EXISTS
                    trg_protect_route_delete
                BEFORE DELETE ON Train_Route_Stations
                WHEN EXISTS (
                    SELECT 1
                    FROM Train_Schedules
                    WHERE train_id = OLD.train_id
                )
                BEGIN
                    SELECT RAISE(
                        ABORT,
                        'Train route cannot be deleted after schedules have been created.'
                    );
                END
                """);

        /*
         * 6. TRAIN CLASS CONFIGURATION PROTECTION
         *
         * Class type, total capacity and fare rate cannot be changed
         * after schedules have been created for that train.
         */

        statement.execute("""
                CREATE TRIGGER IF NOT EXISTS
                    trg_protect_train_class_insert
                BEFORE INSERT ON Train_Classes
                WHEN EXISTS (
                    SELECT 1
                    FROM Train_Schedules
                    WHERE train_id = NEW.train_id
                )
                BEGIN
                    SELECT RAISE(
                        ABORT,
                        'Train classes cannot be changed after schedules have been created.'
                    );
                END
                """);

        statement.execute("""
                CREATE TRIGGER IF NOT EXISTS
                    trg_protect_train_class_update
                BEFORE UPDATE ON Train_Classes
                WHEN EXISTS (
                    SELECT 1
                    FROM Train_Schedules
                    WHERE train_id = OLD.train_id
                       OR train_id = NEW.train_id
                )
                BEGIN
                    SELECT RAISE(
                        ABORT,
                        'Train class configuration cannot be changed after schedules have been created.'
                    );
                END
                """);

        statement.execute("""
                CREATE TRIGGER IF NOT EXISTS
                    trg_protect_train_class_delete
                BEFORE DELETE ON Train_Classes
                WHEN EXISTS (
                    SELECT 1
                    FROM Train_Schedules
                    WHERE train_id = OLD.train_id
                )
                BEGIN
                    SELECT RAISE(
                        ABORT,
                        'Train classes cannot be deleted after schedules have been created.'
                    );
                END
                """);

        /*
         * 7. PHYSICAL SEAT CONFIGURATION PROTECTION
         *
         * Once schedules exist, physical seats cannot be added,
         * removed or renumbered.
         */

        statement.execute("""
                CREATE TRIGGER IF NOT EXISTS
                    trg_protect_class_seat_insert
                BEFORE INSERT ON Train_Class_Seats
                WHEN EXISTS (
                    SELECT 1
                    FROM Train_Classes train_class
                    JOIN Train_Schedules schedule
                      ON schedule.train_id = train_class.train_id
                    WHERE train_class.train_class_id =
                          NEW.train_class_id
                )
                BEGIN
                    SELECT RAISE(
                        ABORT,
                        'Physical seats cannot be changed after schedules have been created.'
                    );
                END
                """);

        statement.execute("""
                CREATE TRIGGER IF NOT EXISTS
                    trg_protect_class_seat_update
                BEFORE UPDATE ON Train_Class_Seats
                WHEN EXISTS (
                    SELECT 1
                    FROM Train_Classes train_class
                    JOIN Train_Schedules schedule
                      ON schedule.train_id = train_class.train_id
                    WHERE train_class.train_class_id =
                          OLD.train_class_id
                       OR train_class.train_class_id =
                          NEW.train_class_id
                )
                BEGIN
                    SELECT RAISE(
                        ABORT,
                        'Physical seats cannot be changed after schedules have been created.'
                    );
                END
                """);

        statement.execute("""
                CREATE TRIGGER IF NOT EXISTS
                    trg_protect_class_seat_delete
                BEFORE DELETE ON Train_Class_Seats
                WHEN EXISTS (
                    SELECT 1
                    FROM Train_Classes train_class
                    JOIN Train_Schedules schedule
                      ON schedule.train_id = train_class.train_id
                    WHERE train_class.train_class_id =
                          OLD.train_class_id
                )
                BEGIN
                    SELECT RAISE(
                        ABORT,
                        'Physical seats cannot be deleted after schedules have been created.'
                    );
                END
                """);

        /*
         * 8. SCHEDULE STOP PROTECTION
         *
         * Once a reservation exists, the schedule's stops cannot
         * be modified or removed.
         */

        statement.execute("""
                CREATE TRIGGER IF NOT EXISTS
                    trg_protect_schedule_stop_insert
                BEFORE INSERT ON Schedule_Stops
                WHEN EXISTS (
                    SELECT 1
                    FROM Reservations
                    WHERE schedule_id = NEW.schedule_id
                )
                BEGIN
                    SELECT RAISE(
                        ABORT,
                        'Schedule stops cannot be changed after reservations exist.'
                    );
                END
                """);

        statement.execute("""
                CREATE TRIGGER IF NOT EXISTS
                    trg_protect_schedule_stop_update
                BEFORE UPDATE ON Schedule_Stops
                WHEN EXISTS (
                    SELECT 1
                    FROM Reservations
                    WHERE schedule_id = OLD.schedule_id
                       OR schedule_id = NEW.schedule_id
                )
                BEGIN
                    SELECT RAISE(
                        ABORT,
                        'Schedule stops cannot be changed after reservations exist.'
                    );
                END
                """);

        statement.execute("""
                CREATE TRIGGER IF NOT EXISTS
                    trg_protect_schedule_stop_delete
                BEFORE DELETE ON Schedule_Stops
                WHEN EXISTS (
                    SELECT 1
                    FROM Reservations
                    WHERE schedule_id = OLD.schedule_id
                )
                BEGIN
                    SELECT RAISE(
                        ABORT,
                        'Schedule stops cannot be deleted after reservations exist.'
                    );
                END
                """);
    }
}
