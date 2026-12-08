
package com.reservation.service;

import com.reservation.model.Train;
import com.reservation.repository.TrainRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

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
}
