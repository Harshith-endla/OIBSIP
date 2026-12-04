
package com.reservation.database;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class DatabaseSchema {

    private static final String CLASS_TYPE_CHECK = "'1A', '2A', '3A', '3E', 'SL', 'CC', "
            + "'EC', '2S', 'FC', 'EA', 'EV', 'VS'";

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

            statement.execute(
                    createTrainScheduleClassesTable(
                            "Train_Schedule_Classes"));
        }

        migrateClassTypeConstraint(connection);

        try (Statement statement = connection.createStatement()) {

            statement.execute("""
                    CREATE TABLE IF NOT EXISTS Reservations (
                        reservation_id INTEGER PRIMARY KEY AUTOINCREMENT,
                        pnr TEXT NOT NULL UNIQUE,
                        user_id INTEGER NOT NULL,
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

                        FOREIGN KEY (schedule_class_id)
                            REFERENCES Train_Schedule_Classes(
                                schedule_class_id
                            )
                    )
                    """);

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

        // Removes the redundant schedule_id from older Reservations tables.
        migrateReservationScheduleId(connection);
    }

    // Returns the CREATE TABLE statement for the class table.
    private static String createTrainScheduleClassesTable(String tableName) {

        return """
                CREATE TABLE IF NOT EXISTS %s (
                    schedule_class_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    schedule_id INTEGER NOT NULL,
                    class_type TEXT NOT NULL
                        CHECK (class_type IN (%s)),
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
                """.formatted(tableName, CLASS_TYPE_CHECK);
    }

    // Adds the class-type CHECK constraint to an existing database.
    private static void migrateClassTypeConstraint(Connection connection)
            throws SQLException {

        if (hasClassTypeCheckConstraint(connection)) {
            return;
        }

        if (!connection.getAutoCommit()) {
            throw new SQLException(
                    "Cannot migrate Train_Schedule_Classes because the "
                            + "database connection is already inside a transaction.");
        }

        validateExistingClassTypes(connection);

        boolean transactionStarted = false;

        try {
            try (Statement statement = connection.createStatement()) {
                statement.execute("PRAGMA foreign_keys = OFF");
            }

            connection.setAutoCommit(false);
            transactionStarted = true;

            try (Statement statement = connection.createStatement()) {

                statement.execute(
                        createTrainScheduleClassesTable(
                                "Train_Schedule_Classes_new"));

                statement.execute("""
                        INSERT INTO Train_Schedule_Classes_new (
                            schedule_class_id,
                            schedule_id,
                            class_type,
                            total_seats,
                            available_seats,
                            fare_per_seat
                        )
                        SELECT
                            schedule_class_id,
                            schedule_id,
                            class_type,
                            total_seats,
                            available_seats,
                            fare_per_seat
                        FROM Train_Schedule_Classes
                        """);

                statement.execute(
                        "DROP TABLE Train_Schedule_Classes");

                statement.execute("""
                        ALTER TABLE Train_Schedule_Classes_new
                        RENAME TO Train_Schedule_Classes
                        """);
            }

            verifyForeignKeys(connection);
            connection.commit();

        } catch (SQLException exception) {

            if (transactionStarted) {
                connection.rollback();
            }

            throw exception;

        } finally {

            if (transactionStarted) {
                connection.setAutoCommit(true);
            }

            try (Statement statement = connection.createStatement()) {
                statement.execute("PRAGMA foreign_keys = ON");
            }
        }
    }

    // Checks whether the class-type CHECK constraint already exists.
    private static boolean hasClassTypeCheckConstraint(Connection connection)
            throws SQLException {

        String sql = """
                SELECT sql
                FROM sqlite_master
                WHERE type = 'table'
                  AND name = 'Train_Schedule_Classes'
                """;

        try (Statement statement = connection.createStatement();
                ResultSet resultSet = statement.executeQuery(sql)) {

            if (!resultSet.next()) {
                return false;
            }

            String tableDefinition = resultSet.getString("sql");

            if (tableDefinition == null) {
                return false;
            }

            String normalizedSql = tableDefinition
                    .toLowerCase(Locale.ROOT)
                    .replaceAll("\\s+", " ");

            return normalizedSql.contains("check (class_type in (");
        }
    }

    // Stops migration if existing records contain unsupported codes.
    private static void validateExistingClassTypes(Connection connection)
            throws SQLException {

        String sql = """
                SELECT DISTINCT class_type
                FROM Train_Schedule_Classes
                WHERE class_type NOT IN (%s)
                """.formatted(CLASS_TYPE_CHECK);

        List<String> unsupportedTypes = new ArrayList<>();

        try (Statement statement = connection.createStatement();
                ResultSet resultSet = statement.executeQuery(sql)) {

            while (resultSet.next()) {
                unsupportedTypes.add(resultSet.getString("class_type"));
            }
        }

        if (!unsupportedTypes.isEmpty()) {
            throw new SQLException(
                    "Cannot add the class-type CHECK constraint. "
                            + "Unsupported class types already exist: "
                            + unsupportedTypes
                            + ". Review these records before migrating.");
        }
    }

    // Migrates Reservations by removing its redundant schedule_id column.
    private static void migrateReservationScheduleId(Connection connection)
            throws SQLException {

        if (!hasColumn(connection, "Reservations", "schedule_id")) {
            return;
        }

        if (!connection.getAutoCommit()) {
            throw new SQLException(
                    "Cannot migrate Reservations because the "
                            + "database connection is already inside a transaction.");
        }

        // Handle databases created before schedule_class_id was introduced.
        if (!hasColumn(connection, "Reservations", "schedule_class_id")) {

            if (getRowCount(connection, "Reservations") > 0
                    || getRowCount(connection, "Reservation_Passengers") > 0) {

                throw new SQLException(
                        "Cannot automatically migrate the older Reservations "
                                + "schema because reservation or passenger records "
                                + "already exist. Back up the database and review "
                                + "the existing records before migrating.");
            }

            try (Statement statement = connection.createStatement()) {
                statement.execute("DROP TABLE Reservation_Passengers");
                statement.execute("DROP TABLE Reservations");
            }

            createCurrentReservationTables(connection);
            return;
        }

        validateReservationScheduleReferences(connection);

        boolean transactionStarted = false;

        try {
            // SQLite requires foreign keys to be disabled before
            // beginning a table-rebuild transaction.
            try (Statement statement = connection.createStatement()) {
                statement.execute("PRAGMA foreign_keys = OFF");
            }

            connection.setAutoCommit(false);
            transactionStarted = true;

            try (Statement statement = connection.createStatement()) {

                statement.execute("""
                        CREATE TABLE Reservations_new (
                            reservation_id INTEGER PRIMARY KEY AUTOINCREMENT,
                            pnr TEXT NOT NULL UNIQUE,
                            user_id INTEGER NOT NULL,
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

                            FOREIGN KEY (schedule_class_id)
                                REFERENCES Train_Schedule_Classes(
                                    schedule_class_id
                                )
                        )
                        """);

                statement.execute("""
                        INSERT INTO Reservations_new (
                            reservation_id,
                            pnr,
                            user_id,
                            schedule_class_id,
                            booking_date,
                            passenger_count,
                            total_fare,
                            status
                        )
                        SELECT
                            reservation_id,
                            pnr,
                            user_id,
                            schedule_class_id,
                            booking_date,
                            passenger_count,
                            total_fare,
                            status
                        FROM Reservations
                        """);

                statement.execute("DROP TABLE Reservations");

                statement.execute("""
                        ALTER TABLE Reservations_new
                        RENAME TO Reservations
                        """);
            }

            verifyForeignKeys(connection);
            connection.commit();

        } catch (SQLException exception) {

            if (transactionStarted) {
                connection.rollback();
            }

            throw exception;

        } finally {

            if (transactionStarted) {
                connection.setAutoCommit(true);
            }

            try (Statement statement = connection.createStatement()) {
                statement.execute("PRAGMA foreign_keys = ON");
            }
        }
    }

    // Creates the current reservation tables after an empty legacy schema
    // is removed.
    private static void createCurrentReservationTables(Connection connection)
            throws SQLException {

        try (Statement statement = connection.createStatement()) {

            statement.execute("""
                    CREATE TABLE Reservations (
                        reservation_id INTEGER PRIMARY KEY AUTOINCREMENT,
                        pnr TEXT NOT NULL UNIQUE,
                        user_id INTEGER NOT NULL,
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

                        FOREIGN KEY (schedule_class_id)
                            REFERENCES Train_Schedule_Classes(
                                schedule_class_id
                            )
                    )
                    """);

            statement.execute("""
                    CREATE TABLE Reservation_Passengers (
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

    // Returns the number of records in a known application table.
    private static int getRowCount(Connection connection, String tableName)
            throws SQLException {

        String sql = "SELECT COUNT(*) FROM " + tableName;

        try (Statement statement = connection.createStatement();
                ResultSet resultSet = statement.executeQuery(sql)) {

            return resultSet.next() ? resultSet.getInt(1) : 0;
        }
    }

    // Confirms that the old schedule ID matches the selected class.
    private static void validateReservationScheduleReferences(
            Connection connection) throws SQLException {

        String sql = """
                SELECT r.reservation_id
                FROM Reservations r
                LEFT JOIN Train_Schedule_Classes sc
                    ON r.schedule_class_id = sc.schedule_class_id
                WHERE sc.schedule_class_id IS NULL
                   OR r.schedule_id <> sc.schedule_id
                """;

        List<Integer> invalidReservations = new ArrayList<>();

        try (Statement statement = connection.createStatement();
                ResultSet resultSet = statement.executeQuery(sql)) {

            while (resultSet.next()) {
                invalidReservations.add(
                        resultSet.getInt("reservation_id"));
            }
        }

        if (!invalidReservations.isEmpty()) {
            throw new SQLException(
                    "Cannot remove Reservations.schedule_id because "
                            + "these reservations have invalid schedule/class "
                            + "relationships: " + invalidReservations);
        }
    }

    // Checks whether a table contains a specified column.
    private static boolean hasColumn(
            Connection connection,
            String tableName,
            String columnName) throws SQLException {

        try (Statement statement = connection.createStatement();
                ResultSet resultSet = statement.executeQuery(
                        "PRAGMA table_info(" + tableName + ")")) {

            while (resultSet.next()) {
                if (columnName.equalsIgnoreCase(
                        resultSet.getString("name"))) {
                    return true;
                }
            }
        }

        return false;
    }

    // Checks all foreign-key relationships after a migration.
    private static void verifyForeignKeys(Connection connection)
            throws SQLException {

        try (Statement statement = connection.createStatement();
                ResultSet resultSet = statement.executeQuery(
                        "PRAGMA foreign_key_check")) {

            if (resultSet.next()) {
                throw new SQLException(
                        "Foreign-key validation failed after migration. "
                                + "Table: " + resultSet.getString("table")
                                + ", row ID: "
                                + resultSet.getString("rowid"));
            }
        }
    }
}
