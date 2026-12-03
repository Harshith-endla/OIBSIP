
package com.reservation.service;

import com.reservation.model.Train;
import com.reservation.model.TrainSchedule;
import com.reservation.repository.TrainRepository;
import com.reservation.repository.TrainScheduleRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class TrainScheduleServiceTest {

        private TrainScheduleRepository scheduleRepository;
        private TrainRepository trainRepository;
        private TrainScheduleService scheduleService;

        @BeforeEach
        void setUp() {

                scheduleRepository = mock(TrainScheduleRepository.class);
                trainRepository = mock(TrainRepository.class);

                scheduleService = new TrainScheduleService(
                                scheduleRepository,
                                trainRepository);
        }

        @Test
        void shouldAddScheduleWithValidDateAndTime() throws Exception {

                Train train = new Train(
                                1,
                                "12345",
                                "Test Express",
                                "Hyderabad",
                                "Chennai");

                when(trainRepository.getTrainById(1))
                                .thenReturn(train);

                when(scheduleRepository.addSchedule(any(TrainSchedule.class)))
                                .thenReturn(true);

                boolean added = scheduleService.addSchedule(
                                1,
                                "2026-12-01",
                                "10:30",
                                "18:45");

                assertTrue(added);

                ArgumentCaptor<TrainSchedule> captor = ArgumentCaptor.forClass(TrainSchedule.class);

                verify(scheduleRepository).addSchedule(captor.capture());

                TrainSchedule savedSchedule = captor.getValue();

                assertEquals("2026-12-01", savedSchedule.getJourneyDate());
                assertEquals("10:30", savedSchedule.getDepartureTime());
                assertEquals("18:45", savedSchedule.getArrivalTime());
        }

        @Test
        void shouldRejectInvalidCalendarDate() {

                assertThrows(
                                IllegalArgumentException.class,
                                () -> scheduleService.addSchedule(
                                                1,
                                                "2026-02-30",
                                                "10:30",
                                                "18:45"));

                verifyNoInteractions(trainRepository, scheduleRepository);
        }

        @Test
        void shouldRejectIncorrectDateFormat() {

                assertThrows(
                                IllegalArgumentException.class,
                                () -> scheduleService.addSchedule(
                                                1,
                                                "01-12-2026",
                                                "10:30",
                                                "18:45"));

                verifyNoInteractions(trainRepository, scheduleRepository);
        }

        @Test
        void shouldRejectInvalidTime() {

                assertThrows(
                                IllegalArgumentException.class,
                                () -> scheduleService.addSchedule(
                                                1,
                                                "2026-12-01",
                                                "25:70",
                                                "18:45"));

                verifyNoInteractions(trainRepository, scheduleRepository);
        }

        @Test
        void shouldRejectTimeContainingSeconds() {

                assertThrows(
                                IllegalArgumentException.class,
                                () -> scheduleService.addSchedule(
                                                1,
                                                "2026-12-01",
                                                "10:30:45",
                                                "18:45"));

                verifyNoInteractions(trainRepository, scheduleRepository);
        }

        @Test
        void shouldRejectBlankJourneyDate() {

                assertThrows(
                                IllegalArgumentException.class,
                                () -> scheduleService.addSchedule(
                                                1,
                                                " ",
                                                "10:30",
                                                "18:45"));

                verifyNoInteractions(trainRepository, scheduleRepository);
        }

        @Test
        void shouldRejectBlankDepartureTime() {

                assertThrows(
                                IllegalArgumentException.class,
                                () -> scheduleService.addSchedule(
                                                1,
                                                "2026-12-01",
                                                " ",
                                                "18:45"));

                verifyNoInteractions(trainRepository, scheduleRepository);
        }

        @Test
        void shouldRejectBlankArrivalTime() {

                assertThrows(
                                IllegalArgumentException.class,
                                () -> scheduleService.addSchedule(
                                                1,
                                                "2026-12-01",
                                                "10:30",
                                                " "));

                verifyNoInteractions(trainRepository, scheduleRepository);
        }

        @Test
        void shouldRejectInvalidDateDuringScheduleUpdate() {

                assertThrows(
                                IllegalArgumentException.class,
                                () -> scheduleService.updateSchedule(
                                                1,
                                                1,
                                                "2026-02-30",
                                                "10:30",
                                                "18:45"));

                verifyNoInteractions(trainRepository, scheduleRepository);
        }
}
