
package com.reservation.database;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseSchema {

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

            // 1. Users table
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

            // 2. Trains table
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS Trains (
                        train_id INTEGER PRIMARY KEY AUTOINCREMENT,
                        train_number TEXT NOT NULL UNIQUE,
                        train_name TEXT NOT NULL,
                        source TEXT NOT NULL,
                        destination TEXT NOT NULL,
                        CHECK (source <> destination)
                    )
                    """);

            // 3. Train_Schedules table
            // Class-specific seats and fares are managed separately
            // in Train_Schedule_Classes.
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS Train_Schedules (
                        schedule_id INTEGER PRIMARY KEY AUTOINCREMENT,
                        train_id INTEGER NOT NULL,
                        journey_date TEXT NOT NULL,
                        departure_time TEXT NOT NULL,
                        arrival_time TEXT NOT NULL,

                        UNIQUE (train_id, journey_date),

                        FOREIGN KEY (train_id)
                            REFERENCES Trains(train_id)
                    )
                    """);

            // 4. Train_Schedule_Classes table
            // Each schedule can offer multiple travel classes.
            // Seat availability and fare are maintained independently
            // for every class.
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS Train_Schedule_Classes (
                        schedule_class_id INTEGER PRIMARY KEY AUTOINCREMENT,
                        schedule_id INTEGER NOT NULL,
                        class_type TEXT NOT NULL
                            CHECK (length(trim(class_type)) > 0),
                        total_seats INTEGER NOT NULL
                            CHECK (total_seats > 0),
                        available_seats INTEGER NOT NULL
                            CHECK (
                                available_seats >= 0
                                AND available_seats <= total_seats
                            ),
                        fare_per_seat INTEGER NOT NULL
                            CHECK (fare_per_seat >= 0),

                        UNIQUE (schedule_id, class_type),
                        UNIQUE (schedule_class_id, schedule_id),

                        FOREIGN KEY (schedule_id)
                            REFERENCES Train_Schedules(schedule_id)
                    )
                    """);

            // 5. Reservations table
            // Every reservation must reference the selected
            // class belonging to its train schedule.
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS Reservations (
                        reservation_id INTEGER PRIMARY KEY AUTOINCREMENT,
                        pnr TEXT NOT NULL UNIQUE,
                        user_id INTEGER NOT NULL,
                        schedule_id INTEGER NOT NULL,
                        schedule_class_id INTEGER NOT NULL,
                        booking_date TEXT NOT NULL,
                        passenger_count INTEGER NOT NULL
                            CHECK (passenger_count BETWEEN 1 AND 7),
                        total_fare INTEGER NOT NULL
                            CHECK (total_fare >= 0),
                        status TEXT NOT NULL DEFAULT 'BOOKED'
                            CHECK (status IN ('BOOKED', 'CANCELLED')),

                        UNIQUE (reservation_id, schedule_class_id),

                        FOREIGN KEY (user_id)
                            REFERENCES Users(user_id),

                        FOREIGN KEY (schedule_id)
                            REFERENCES Train_Schedules(schedule_id),

                        FOREIGN KEY (schedule_class_id, schedule_id)
                            REFERENCES Train_Schedule_Classes(
                                schedule_class_id, schedule_id
                            )
                    )
                    """);

            // 6. Reservation_Passengers table
            // Each passenger belongs to the class selected
            // for their reservation.
            // Seat numbers are unique within a schedule class,
            // not across all classes.
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS Reservation_Passengers (
                        passenger_id INTEGER PRIMARY KEY AUTOINCREMENT,
                        reservation_id INTEGER NOT NULL,
                        schedule_class_id INTEGER NOT NULL,
                        passenger_name TEXT NOT NULL,
                        date_of_birth TEXT NOT NULL,
                        gender TEXT NOT NULL
                            CHECK (gender IN ('MALE', 'FEMALE', 'OTHER')),
                        seat_number TEXT,

                        UNIQUE (schedule_class_id, seat_number),

                        FOREIGN KEY (reservation_id, schedule_class_id)
                            REFERENCES Reservations(
                                reservation_id, schedule_class_id
                            )
                    )
                    """);
        }
    }
}
