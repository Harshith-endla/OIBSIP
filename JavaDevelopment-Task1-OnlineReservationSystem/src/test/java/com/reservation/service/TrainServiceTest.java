
package com.reservation.service;

import com.reservation.database.DatabaseSchema;
import com.reservation.model.Train;
import com.reservation.model.TrainClass;
import com.reservation.repository.TrainClassRepository;
import com.reservation.repository.TrainClassSeatRepository;
import com.reservation.repository.TrainRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class TrainServiceTest {

        private TrainRepository trainRepository;
        private TrainService trainService;

        @BeforeEach
        void setUp() {

                trainRepository = mock(TrainRepository.class);

                trainService = new TrainService(trainRepository);
        }

        @Test
        void shouldAddTrainSuccessfully() throws Exception {

                when(trainRepository.existsByTrainNumber("12345"))
                                .thenReturn(false);

                when(trainRepository.addTrain(any(Train.class)))
                                .thenReturn(true);

                boolean added = trainService.addTrain(
                                "12345",
                                "Test Express");

                assertTrue(added);

                verify(trainRepository).existsByTrainNumber("12345");
                verify(trainRepository).addTrain(any(Train.class));
        }

        @Test
        void shouldRejectDuplicateTrainNumberDuringAddition()
                        throws Exception {

                when(trainRepository.existsByTrainNumber("12345"))
                                .thenReturn(true);

                assertThrows(
                                IllegalArgumentException.class,
                                () -> trainService.addTrain(
                                                "12345",
                                                "Test Express"));

                verify(trainRepository).existsByTrainNumber("12345");

                verify(trainRepository, never())
                                .addTrain(any(Train.class));
        }

        @Test
        void shouldRejectTrainNumberUsedByAnotherTrainDuringUpdate()
                        throws Exception {

                when(trainRepository.existsByTrainNumberExcludingTrainId(
                                "12345", 1))
                                .thenReturn(true);

                assertThrows(
                                IllegalArgumentException.class,
                                () -> trainService.updateTrain(
                                                1,
                                                "12345",
                                                "Test Express"));

                verify(trainRepository)
                                .existsByTrainNumberExcludingTrainId("12345", 1);

                verify(trainRepository, never())
                                .updateTrain(any(Train.class));
        }

        @Test
        void shouldAllowTrainToRetainItsOwnNumberDuringUpdate()
                        throws Exception {

                when(trainRepository.existsByTrainNumberExcludingTrainId(
                                "12345", 1))
                                .thenReturn(false);

                when(trainRepository.updateTrain(any(Train.class)))
                                .thenReturn(true);

                boolean updated = trainService.updateTrain(
                                1,
                                "12345",
                                "Test Express");

                assertTrue(updated);

                verify(trainRepository)
                                .existsByTrainNumberExcludingTrainId("12345", 1);

                verify(trainRepository).updateTrain(any(Train.class));
        }

        @Test
        void shouldReturnTrueWhenTrainNumberAlreadyExists()
                        throws Exception {

                when(trainRepository.existsByTrainNumber("12345"))
                                .thenReturn(true);

                assertTrue(
                                trainService.isTrainNumberAlreadyUsed("12345"));
        }

        @Test
        void shouldReturnFalseWhenTrainNumberDoesNotExist()
                        throws Exception {

                when(trainRepository.existsByTrainNumber("99999"))
                                .thenReturn(false);

                assertFalse(
                                trainService.isTrainNumberAlreadyUsed("99999"));
        }

        @Test
        void shouldRejectBlankTrainNumberDuringExistenceCheck() {

                assertThrows(
                                IllegalArgumentException.class,
                                () -> trainService.isTrainNumberAlreadyUsed("  "));

                verifyNoInteractions(trainRepository);
        }

        @Test
        void shouldRejectBlankTrainNumberDuringUpdateCheck() {

                assertThrows(
                                IllegalArgumentException.class,
                                () -> trainService.isTrainNumberUsedByAnotherTrain(
                                                "  ", 1));

                verifyNoInteractions(trainRepository);
        }

        @Test
        void shouldRollbackTrainClassesAndSeatsWhenClassInsertionFails()
                        throws Exception {

                try (Connection connection = DriverManager.getConnection(
                                "jdbc:sqlite::memory:")) {

                        DatabaseSchema.createTables(connection);

                        TrainService realTrainService = new TrainService(
                                        new TrainRepository(),
                                        new TrainClassRepository(),
                                        new TrainClassSeatRepository(),
                                        new TrainClassService());

                        Train train = new Train(
                                        "TEST123",
                                        "Rollback Test Express");

                        List<TrainClass> trainClasses = List.of(
                                        new TrainClass(0, "SL", 2, 1000),
                                        new TrainClass(0, "SL", 2, 2000));

                        assertThrows(
                                        IllegalArgumentException.class,
                                        () -> realTrainService.addTrainWithClasses(
                                                        connection,
                                                        train,
                                                        trainClasses));

                        assertEquals(
                                        0,
                                        countRows(
                                                        connection,
                                                        "SELECT COUNT(*) FROM Trains "
                                                                        + "WHERE train_number = ?",
                                                        "TEST123"));

                        assertEquals(
                                        0,
                                        countRows(
                                                        connection,
                                                        "SELECT COUNT(*) FROM Train_Classes "
                                                                        + "WHERE train_id IN "
                                                                        + "(SELECT train_id FROM Trains "
                                                                        + "WHERE train_number = ?)",
                                                        "TEST123"));

                        assertEquals(
                                        0,
                                        countRows(
                                                        connection,
                                                        "SELECT COUNT(*) FROM Train_Class_Seats "
                                                                        + "WHERE train_class_id IN "
                                                                        + "(SELECT train_class_id "
                                                                        + "FROM Train_Classes "
                                                                        + "WHERE train_id IN "
                                                                        + "(SELECT train_id FROM Trains "
                                                                        + "WHERE train_number = ?))",
                                                        "TEST123"));
                }
        }

        private int countRows(
                        Connection connection,
                        String sql,
                        String trainNumber) throws Exception {

                try (PreparedStatement statement = connection.prepareStatement(sql)) {

                        statement.setString(1, trainNumber);

                        try (ResultSet resultSet = statement.executeQuery()) {

                                assertTrue(resultSet.next());

                                return resultSet.getInt(1);
                        }
                }
        }
}
