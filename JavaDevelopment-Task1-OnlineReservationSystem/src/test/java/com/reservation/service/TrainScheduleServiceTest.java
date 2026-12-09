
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
        void shouldAddScheduleWithValidDateAndDateTime() throws Exception {

                Train train = new Train(
                                1,
                                "12345",
                                "Test Express");

                when(trainRepository.getTrainById(1))
                                .thenReturn(train);

                when(scheduleRepository.existsByTrainIdAndServiceDateAndDirection(
                                1, "2026-12-01", "OUTBOUND"))
                                .thenReturn(false);

                when(scheduleRepository.addSchedule(any(TrainSchedule.class)))
                                .thenReturn(true);

                boolean added = scheduleService.addSchedule(
                                1,
                                "2026-12-01",
                                "OUTBOUND",
                                "2026-12-01T10:30:00",
                                null);

                assertTrue(added);

                ArgumentCaptor<TrainSchedule> captor = ArgumentCaptor.forClass(TrainSchedule.class);

                verify(scheduleRepository).addSchedule(captor.capture());

                TrainSchedule savedSchedule = captor.getValue();

                assertEquals("2026-12-01", savedSchedule.getServiceDate());
                assertEquals("OUTBOUND", savedSchedule.getDirection());
                assertEquals(
                                "2026-12-01T10:30:00",
                                savedSchedule.getDepartureDateTime());
                assertNull(savedSchedule.getReturnOfScheduleId());
        }

        @Test
        void shouldRejectInvalidCalendarDate() {

                assertThrows(
                                IllegalArgumentException.class,
                                () -> scheduleService.addSchedule(
                                                1,
                                                "2026-02-30",
                                                "OUTBOUND",
                                                "2026-02-30T10:30:00",
                                                null));

                verifyNoInteractions(trainRepository, scheduleRepository);
        }

        @Test
        void shouldRejectIncorrectDateFormat() {

                assertThrows(
                                IllegalArgumentException.class,
                                () -> scheduleService.addSchedule(
                                                1,
                                                "01-12-2026",
                                                "OUTBOUND",
                                                "2026-12-01T10:30:00",
                                                null));

                verifyNoInteractions(trainRepository, scheduleRepository);
        }

        @Test
        void shouldRejectInvalidDateTime() {

                assertThrows(
                                IllegalArgumentException.class,
                                () -> scheduleService.addSchedule(
                                                1,
                                                "2026-12-01",
                                                "OUTBOUND",
                                                "2026-12-01T25:70:00",
                                                null));

                verifyNoInteractions(trainRepository, scheduleRepository);
        }

        @Test
        void shouldRejectIncorrectDateTimeFormat() {

                assertThrows(
                                IllegalArgumentException.class,
                                () -> scheduleService.addSchedule(
                                                1,
                                                "2026-12-01",
                                                "OUTBOUND",
                                                "10:30",
                                                null));

                verifyNoInteractions(trainRepository, scheduleRepository);
        }

        @Test
        void shouldRejectDepartureDateTimeWithDifferentServiceDate() {

                assertThrows(
                                IllegalArgumentException.class,
                                () -> scheduleService.addSchedule(
                                                1,
                                                "2026-12-01",
                                                "OUTBOUND",
                                                "2026-12-02T10:30:00",
                                                null));

                verifyNoInteractions(trainRepository, scheduleRepository);
        }

        @Test
        void shouldRejectBlankServiceDate() {

                assertThrows(
                                IllegalArgumentException.class,
                                () -> scheduleService.addSchedule(
                                                1,
                                                " ",
                                                "OUTBOUND",
                                                "2026-12-01T10:30:00",
                                                null));

                verifyNoInteractions(trainRepository, scheduleRepository);
        }

        @Test
        void shouldRejectBlankDirection() {

                assertThrows(
                                IllegalArgumentException.class,
                                () -> scheduleService.addSchedule(
                                                1,
                                                "2026-12-01",
                                                " ",
                                                "2026-12-01T10:30:00",
                                                null));

                verifyNoInteractions(trainRepository, scheduleRepository);
        }

        @Test
        void shouldRejectBlankDepartureDateTime() {

                assertThrows(
                                IllegalArgumentException.class,
                                () -> scheduleService.addSchedule(
                                                1,
                                                "2026-12-01",
                                                "OUTBOUND",
                                                " ",
                                                null));

                verifyNoInteractions(trainRepository, scheduleRepository);
        }

        @Test
        void shouldRejectInvalidDirection() {

                assertThrows(
                                IllegalArgumentException.class,
                                () -> scheduleService.addSchedule(
                                                1,
                                                "2026-12-01",
                                                "ONE_WAY",
                                                "2026-12-01T10:30:00",
                                                null));

                verifyNoInteractions(trainRepository, scheduleRepository);
        }

        @Test
        void shouldRejectOutboundScheduleWithReturnReference() {

                assertThrows(
                                IllegalArgumentException.class,
                                () -> scheduleService.addSchedule(
                                                1,
                                                "2026-12-01",
                                                "OUTBOUND",
                                                "2026-12-01T10:30:00",
                                                5));

                verifyNoInteractions(trainRepository, scheduleRepository);
        }

        @Test
        void shouldRejectReturnScheduleWithoutOutboundReference() {

                assertThrows(
                                IllegalArgumentException.class,
                                () -> scheduleService.addSchedule(
                                                1,
                                                "2026-12-01",
                                                "RETURN",
                                                "2026-12-01T18:45:00",
                                                null));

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
                                                "OUTBOUND",
                                                "2026-02-30T10:30:00",
                                                null));

                verifyNoInteractions(trainRepository, scheduleRepository);
        }
}
