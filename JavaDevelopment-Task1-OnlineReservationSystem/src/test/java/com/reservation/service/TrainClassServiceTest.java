
package com.reservation.service;

import com.reservation.database.DatabaseSchema;
import com.reservation.model.Train;
import com.reservation.model.TrainClass;
import com.reservation.model.TrainClassSeat;
import com.reservation.repository.TrainClassRepository;
import com.reservation.repository.TrainClassSeatRepository;
import com.reservation.repository.TrainRepository;

import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TrainClassServiceTest {

    private static final String DATABASE_URL = "jdbc:sqlite:file:train_class_rollback_test?mode=memory&cache=shared";

    @Test
    void shouldRollbackTrainClassAndSeatsWhenSeatGenerationFails()
            throws Exception {

        try (Connection anchorConnection = openDatabase()) {

            int trainId = insertTrain(anchorConnection);

            TrainRepository trainRepository = createTrainRepositoryMock(trainId);

            TrainClassRepository trainClassRepository = new TrainClassRepository() {

                @Override
                public boolean existsByTrainIdAndClassType(
                        int id,
                        String classType) {
                    return false;
                }
            };

            TrainClassSeatRepository seatRepository = new TrainClassSeatRepository() {

                private int insertAttempts;

                @Override
                public boolean addSeat(
                        Connection connection,
                        TrainClassSeat seat) throws SQLException {

                    insertAttempts++;

                    if (insertAttempts == 2) {
                        throw new SQLException(
                                "Simulated seat generation failure.");
                    }

                    return super.addSeat(connection, seat);
                }
            };

            TrainClassService service = createService(
                    trainId,
                    trainClassRepository,
                    trainRepository,
                    seatRepository);

            assertThrows(
                    SQLException.class,
                    () -> service.addTrainClass(
                            trainId,
                            "SL",
                            3,
                            1000));

            assertEquals(
                    0,
                    countRows(
                            anchorConnection,
                            "SELECT COUNT(*) FROM Train_Classes "
                                    + "WHERE train_id = ?",
                            trainId));

            assertEquals(
                    0,
                    countRows(
                            anchorConnection,
                            "SELECT COUNT(*) FROM Train_Class_Seats"));

            assertEquals(
                    1,
                    countRows(
                            anchorConnection,
                            "SELECT COUNT(*) FROM Trains "
                                    + "WHERE train_id = ?",
                            trainId));

            verify(trainRepository).getTrainById(trainId);
        }
    }

    @Test
    void shouldIncreasePhysicalSeatCapacity()
            throws Exception {

        try (Connection anchorConnection = openDatabase()) {

            int trainId = insertTrain(anchorConnection);

            int trainClassId = insertTrainClass(
                    anchorConnection, trainId, 3, 1000);

            insertSeats(anchorConnection, trainClassId, 3);

            TrainRepository trainRepository = createTrainRepositoryMock(trainId);

            TrainClassRepository trainClassRepository = createTrainClassRepository();

            TrainClassService service = createService(
                    trainId,
                    trainClassRepository,
                    trainRepository,
                    new TrainClassSeatRepository());

            assertTrue(service.updateTrainClass(
                    trainClassId,
                    trainId,
                    "SL",
                    5,
                    1000));

            assertEquals(
                    5,
                    getTotalSeats(anchorConnection, trainClassId));

            assertEquals(
                    5,
                    countSeats(anchorConnection, trainClassId));

            assertEquals(
                    List.of("1", "2", "3", "4", "5"),
                    getSeatNumbers(anchorConnection, trainClassId));
        }
    }

    @Test
    void shouldDecreasePhysicalSeatCapacity()
            throws Exception {

        try (Connection anchorConnection = openDatabase()) {

            int trainId = insertTrain(anchorConnection);

            int trainClassId = insertTrainClass(
                    anchorConnection, trainId, 5, 1000);

            insertSeats(anchorConnection, trainClassId, 5);

            TrainRepository trainRepository = createTrainRepositoryMock(trainId);

            TrainClassRepository trainClassRepository = createTrainClassRepository();

            TrainClassService service = createService(
                    trainId,
                    trainClassRepository,
                    trainRepository,
                    new TrainClassSeatRepository());

            assertTrue(service.updateTrainClass(
                    trainClassId,
                    trainId,
                    "SL",
                    3,
                    1000));

            assertEquals(
                    3,
                    getTotalSeats(anchorConnection, trainClassId));

            assertEquals(
                    3,
                    countSeats(anchorConnection, trainClassId));

            assertEquals(
                    List.of("1", "2", "3"),
                    getSeatNumbers(anchorConnection, trainClassId));
        }
    }

    @Test
    void shouldNotChangePhysicalSeatsWhenOnlyFareIsUpdated()
            throws Exception {

        try (Connection anchorConnection = openDatabase()) {

            int trainId = insertTrain(anchorConnection);

            int trainClassId = insertTrainClass(
                    anchorConnection, trainId, 3, 1000);

            insertSeats(anchorConnection, trainClassId, 3);

            List<String> originalSeatNumbers = getSeatNumbers(anchorConnection, trainClassId);

            TrainRepository trainRepository = createTrainRepositoryMock(trainId);

            TrainClassRepository trainClassRepository = createTrainClassRepository();

            TrainClassService service = createService(
                    trainId,
                    trainClassRepository,
                    trainRepository,
                    new TrainClassSeatRepository());

            assertTrue(service.updateTrainClass(
                    trainClassId,
                    trainId,
                    "SL",
                    3,
                    1500));

            assertEquals(
                    1500,
                    getFarePerKmPaise(anchorConnection, trainClassId));

            assertEquals(
                    3,
                    countSeats(anchorConnection, trainClassId));

            assertEquals(
                    originalSeatNumbers,
                    getSeatNumbers(anchorConnection, trainClassId));
        }
    }

    @Test
    void shouldRollbackSeatChangesWhenTrainClassUpdateFails()
            throws Exception {

        try (Connection anchorConnection = openDatabase()) {

            int trainId = insertTrain(anchorConnection);

            int trainClassId = insertTrainClass(
                    anchorConnection, trainId, 3, 1000);

            insertSeats(anchorConnection, trainClassId, 3);

            TrainRepository trainRepository = createTrainRepositoryMock(trainId);

            TrainClassRepository trainClassRepository = new TrainClassRepository() {

                @Override
                public boolean existsByTrainIdAndClassTypeExcludingId(
                        int id,
                        String classType,
                        int excludedTrainClassId) {
                    return false;
                }

                @Override
                public boolean updateTrainClass(
                        Connection connection,
                        TrainClass trainClass) {
                    return false;
                }
            };

            TrainClassService service = createService(
                    trainId,
                    trainClassRepository,
                    trainRepository,
                    new TrainClassSeatRepository());

            assertThrows(
                    SQLException.class,
                    () -> service.updateTrainClass(
                            trainClassId,
                            trainId,
                            "SL",
                            5,
                            1000));

            assertEquals(
                    3,
                    getTotalSeats(anchorConnection, trainClassId));

            assertEquals(
                    3,
                    countSeats(anchorConnection, trainClassId));

            assertEquals(
                    List.of("1", "2", "3"),
                    getSeatNumbers(anchorConnection, trainClassId));
        }
    }

    private Connection openDatabase() throws SQLException {

        Connection connection = DriverManager.getConnection(DATABASE_URL);

        enableForeignKeys(connection);
        DatabaseSchema.createTables(connection);

        return connection;
    }

    private void enableForeignKeys(Connection connection)
            throws SQLException {

        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
        }
    }

    private TrainRepository createTrainRepositoryMock(int trainId)
            throws SQLException {

        TrainRepository trainRepository = mock(TrainRepository.class);

        when(trainRepository.getTrainById(trainId))
                .thenReturn(new Train(
                        trainId,
                        "12345",
                        "Rollback Test Express"));

        return trainRepository;
    }

    private TrainClassRepository createTrainClassRepository() {

        return new TrainClassRepository() {

            @Override
            public boolean existsByTrainIdAndClassTypeExcludingId(
                    int trainId,
                    String classType,
                    int excludedTrainClassId) {
                return false;
            }
        };
    }

    private TrainClassService createService(
            int trainId,
            TrainClassRepository trainClassRepository,
            TrainRepository trainRepository,
            TrainClassSeatRepository seatRepository) {

        TrainClassSeatService seatService = new TrainClassSeatService(
                seatRepository,
                trainClassRepository);

        return new TrainClassService(
                trainClassRepository,
                trainRepository,
                seatService,
                () -> {
                    try {
                        Connection connection = DriverManager.getConnection(DATABASE_URL);

                        enableForeignKeys(connection);

                        return connection;

                    } catch (SQLException exception) {
                        throw new RuntimeException(
                                "Failed to open test database connection.",
                                exception);
                    }
                });
    }

    private int insertTrain(Connection connection)
            throws SQLException {

        String sql = """
                INSERT INTO Trains (train_number, train_name)
                VALUES (?, ?)
                """;

        try (PreparedStatement statement = connection.prepareStatement(
                sql,
                Statement.RETURN_GENERATED_KEYS)) {

            statement.setString(1, "12345");
            statement.setString(2, "Rollback Test Express");

            assertEquals(1, statement.executeUpdate());

            try (ResultSet generatedKeys = statement.getGeneratedKeys()) {

                assertTrue(generatedKeys.next());

                return generatedKeys.getInt(1);
            }
        }
    }

    private int insertTrainClass(
            Connection connection,
            int trainId,
            int totalSeats,
            long farePerKmPaise) throws SQLException {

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
                sql,
                Statement.RETURN_GENERATED_KEYS)) {

            statement.setInt(1, trainId);
            statement.setString(2, "SL");
            statement.setInt(3, totalSeats);
            statement.setLong(4, farePerKmPaise);

            assertEquals(1, statement.executeUpdate());

            try (ResultSet generatedKeys = statement.getGeneratedKeys()) {

                assertTrue(generatedKeys.next());

                return generatedKeys.getInt(1);
            }
        }
    }

    private void insertSeats(
            Connection connection,
            int trainClassId,
            int totalSeats) throws SQLException {

        String sql = """
                INSERT INTO Train_Class_Seats (
                    train_class_id,
                    seat_number
                )
                VALUES (?, ?)
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            for (int seatNumber = 1; seatNumber <= totalSeats; seatNumber++) {

                statement.setInt(1, trainClassId);
                statement.setString(2, String.valueOf(seatNumber));

                assertEquals(1, statement.executeUpdate());
            }
        }
    }

    private int getTotalSeats(
            Connection connection,
            int trainClassId) throws SQLException {

        String sql = """
                SELECT total_seats
                FROM Train_Classes
                WHERE train_class_id = ?
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, trainClassId);

            try (ResultSet resultSet = statement.executeQuery()) {

                assertTrue(resultSet.next());

                return resultSet.getInt("total_seats");
            }
        }
    }

    private long getFarePerKmPaise(
            Connection connection,
            int trainClassId) throws SQLException {

        String sql = """
                SELECT fare_per_km_paise
                FROM Train_Classes
                WHERE train_class_id = ?
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, trainClassId);

            try (ResultSet resultSet = statement.executeQuery()) {

                assertTrue(resultSet.next());

                return resultSet.getLong("fare_per_km_paise");
            }
        }
    }

    private int countSeats(
            Connection connection,
            int trainClassId) throws SQLException {

        String sql = """
                SELECT COUNT(*)
                FROM Train_Class_Seats
                WHERE train_class_id = ?
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, trainClassId);

            try (ResultSet resultSet = statement.executeQuery()) {

                assertTrue(resultSet.next());

                return resultSet.getInt(1);
            }
        }
    }

    private List<String> getSeatNumbers(
            Connection connection,
            int trainClassId) throws SQLException {

        String sql = """
                SELECT seat_number
                FROM Train_Class_Seats
                WHERE train_class_id = ?
                ORDER BY CAST(seat_number AS INTEGER)
                """;

        List<String> seatNumbers = new ArrayList<>();

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, trainClassId);

            try (ResultSet resultSet = statement.executeQuery()) {

                while (resultSet.next()) {
                    seatNumbers.add(
                            resultSet.getString("seat_number"));
                }
            }
        }

        return seatNumbers;
    }

    private int countRows(
            Connection connection,
            String sql) throws SQLException {

        try (Statement statement = connection.createStatement();
                ResultSet resultSet = statement.executeQuery(sql)) {

            assertTrue(resultSet.next());

            return resultSet.getInt(1);
        }
    }

    private int countRows(
            Connection connection,
            String sql,
            int trainId) throws SQLException {

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, trainId);

            try (ResultSet resultSet = statement.executeQuery()) {

                assertTrue(resultSet.next());

                return resultSet.getInt(1);
            }
        }
    }
}
