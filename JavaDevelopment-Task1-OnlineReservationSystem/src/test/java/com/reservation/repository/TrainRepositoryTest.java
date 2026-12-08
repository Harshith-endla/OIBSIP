
package com.reservation.repository;

import com.reservation.database.DatabaseConnection;
import com.reservation.database.DatabaseSchema;
import com.reservation.model.Train;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class TrainRepositoryTest {

        private TrainRepository trainRepository;
        private final List<String> createdTrainNumbers = new ArrayList<>();

        @BeforeEach
        void setUp() throws SQLException {

                DatabaseSchema.createTables();

                trainRepository = new TrainRepository();
        }

        @AfterEach
        void tearDown() throws SQLException {

                try (Connection connection = DatabaseConnection.getConnection();
                                PreparedStatement statement = connection.prepareStatement(
                                                "DELETE FROM Trains WHERE train_number = ?")) {

                        for (String trainNumber : createdTrainNumbers) {

                                statement.setString(1, trainNumber);
                                statement.executeUpdate();
                        }
                }
        }

        @Test
        void shouldAddTrainSuccessfully() throws Exception {

                Train train = createTrain();

                boolean added = trainRepository.addTrain(train);

                assertTrue(added);
                assertTrue(
                                trainRepository.existsByTrainNumber(
                                                train.getTrainNumber()));
        }

        @Test
        void shouldDetectExistingTrainNumber() throws Exception {

                Train train = createTrain();

                trainRepository.addTrain(train);

                assertTrue(
                                trainRepository.existsByTrainNumber(
                                                train.getTrainNumber()));
        }

        @Test
        void shouldReturnFalseForNonExistingTrainNumber()
                        throws Exception {

                String trainNumber = generateTrainNumber();

                assertFalse(
                                trainRepository.existsByTrainNumber(trainNumber));
        }

        @Test
        void shouldDetectTrainNumberUsedByAnotherTrain()
                        throws Exception {

                Train firstTrain = createTrain();
                Train secondTrain = createTrain();

                trainRepository.addTrain(firstTrain);
                trainRepository.addTrain(secondTrain);

                int secondTrainId = trainRepository.getAllTrains()
                                .stream()
                                .filter(train -> train.getTrainNumber()
                                                .equals(secondTrain.getTrainNumber()))
                                .findFirst()
                                .orElseThrow()
                                .getTrainId();

                assertTrue(
                                trainRepository.existsByTrainNumberExcludingTrainId(
                                                firstTrain.getTrainNumber(),
                                                secondTrainId));
        }

        @Test
        void shouldAllowTrainToRetainItsOwnNumber()
                        throws Exception {

                Train train = createTrain();

                trainRepository.addTrain(train);

                int trainId = trainRepository.getAllTrains()
                                .stream()
                                .filter(existingTrain -> existingTrain.getTrainNumber()
                                                .equals(train.getTrainNumber()))
                                .findFirst()
                                .orElseThrow()
                                .getTrainId();

                assertFalse(
                                trainRepository.existsByTrainNumberExcludingTrainId(
                                                train.getTrainNumber(),
                                                trainId));
        }

        @Test
        void shouldRejectDuplicateTrainNumberAtDatabaseLevel()
                        throws Exception {

                Train firstTrain = createTrain();
                trainRepository.addTrain(firstTrain);

                Train duplicateTrain = new Train(
                                firstTrain.getTrainNumber(),
                                "Duplicate Train");

                assertThrows(
                                SQLException.class,
                                () -> trainRepository.addTrain(duplicateTrain));
        }

        // Creates a train with a unique test number.
        private Train createTrain() {

                String trainNumber = generateTrainNumber();

                createdTrainNumbers.add(trainNumber);

                return new Train(
                                trainNumber,
                                "Test Express");
        }

        // Generates a unique train number for each test record.
        private String generateTrainNumber() {

                return "TEST-" + UUID.randomUUID()
                                .toString()
                                .substring(0, 8);
        }
}
