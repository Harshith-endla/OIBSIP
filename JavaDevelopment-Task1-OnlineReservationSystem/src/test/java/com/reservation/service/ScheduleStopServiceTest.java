package com.reservation.service;

import com.reservation.model.ScheduleStop;
import com.reservation.model.TrainRouteStation;
import com.reservation.model.TrainSchedule;
import com.reservation.repository.ScheduleStopRepository;
import com.reservation.repository.TrainRouteStationRepository;
import com.reservation.repository.TrainScheduleRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ScheduleStopServiceTest {

    private ScheduleStopRepository stopRepository;
    private TrainScheduleRepository scheduleRepository;
    private TrainRouteStationRepository routeRepository;
    private ScheduleStopService stopService;

    @BeforeEach
    void setUp() {
        stopRepository = mock(ScheduleStopRepository.class);
        scheduleRepository = mock(TrainScheduleRepository.class);
        routeRepository = mock(TrainRouteStationRepository.class);

        stopService = new ScheduleStopService(
                stopRepository,
                scheduleRepository,
                routeRepository);
    }

    @Test
    void shouldConfigureCompleteOutboundStops() throws Exception {

        TrainSchedule schedule = schedule("OUTBOUND");
        List<TrainRouteStation> route = route();
        List<ScheduleStop> stops = List.of(
                stop(1, 11, 1, null, "2027-01-10T08:00:00"),
                stop(1, 12, 2, "2027-01-10T09:00:00", "2027-01-10T09:10:00"),
                stop(1, 13, 3, "2027-01-10T10:00:00", null));

        when(scheduleRepository.getScheduleById(1)).thenReturn(schedule);
        when(routeRepository.getRouteByTrainId(5)).thenReturn(route);

        stopService.configureScheduleStops(1, stops);

        verify(stopRepository).replaceScheduleStops(1, stops);
    }

    @Test
    void shouldReverseRouteForReturnSchedule() throws Exception {

        TrainSchedule schedule = schedule("RETURN");
        List<ScheduleStop> stops = List.of(
                stop(1, 13, 1, null, "2027-01-10T08:00:00"),
                stop(1, 12, 2, "2027-01-10T09:00:00", "2027-01-10T09:10:00"),
                stop(1, 11, 3, "2027-01-10T10:00:00", null));

        when(scheduleRepository.getScheduleById(1)).thenReturn(schedule);
        when(routeRepository.getRouteByTrainId(5)).thenReturn(route());

        stopService.configureScheduleStops(1, stops);

        verify(stopRepository).replaceScheduleStops(1, stops);
    }

    @Test
    void shouldRejectIncompleteStopList() throws Exception {

        when(scheduleRepository.getScheduleById(1))
                .thenReturn(schedule("OUTBOUND"));
        when(routeRepository.getRouteByTrainId(5)).thenReturn(route());

        List<ScheduleStop> stops = List.of(
                stop(1, 11, 1, null, "2027-01-10T08:00:00"),
                stop(1, 12, 2, "2027-01-10T09:00:00", null));

        assertThrows(
                IllegalArgumentException.class,
                () -> stopService.configureScheduleStops(1, stops));

        verify(stopRepository, never()).replaceScheduleStops(1, stops);
    }

    @Test
    void shouldRejectStopThatDoesNotMatchRoute() throws Exception {

        when(scheduleRepository.getScheduleById(1))
                .thenReturn(schedule("OUTBOUND"));
        when(routeRepository.getRouteByTrainId(5)).thenReturn(route());

        List<ScheduleStop> stops = List.of(
                stop(1, 11, 1, null, "2027-01-10T08:00:00"),
                stop(1, 99, 2, "2027-01-10T09:00:00", "2027-01-10T09:10:00"),
                stop(1, 13, 3, "2027-01-10T10:00:00", null));

        assertThrows(
                IllegalArgumentException.class,
                () -> stopService.configureScheduleStops(1, stops));

        verify(stopRepository, never()).replaceScheduleStops(1, stops);
    }

    @Test
    void shouldRejectFirstDepartureThatDiffersFromSchedule() throws Exception {

        when(scheduleRepository.getScheduleById(1))
                .thenReturn(schedule("OUTBOUND"));
        when(routeRepository.getRouteByTrainId(5)).thenReturn(route());

        List<ScheduleStop> stops = List.of(
                stop(1, 11, 1, null, "2027-01-10T08:30:00"),
                stop(1, 12, 2, "2027-01-10T09:00:00", "2027-01-10T09:10:00"),
                stop(1, 13, 3, "2027-01-10T10:00:00", null));

        assertThrows(
                IllegalArgumentException.class,
                () -> stopService.configureScheduleStops(1, stops));

        verify(stopRepository, never()).replaceScheduleStops(1, stops);
    }

    @Test
    void shouldRejectArrivalBeforePreviousDeparture() throws Exception {

        when(scheduleRepository.getScheduleById(1))
                .thenReturn(schedule("OUTBOUND"));
        when(routeRepository.getRouteByTrainId(5)).thenReturn(route());

        List<ScheduleStop> stops = List.of(
                stop(1, 11, 1, null, "2027-01-10T08:00:00"),
                stop(1, 12, 2, "2027-01-10T07:50:00", "2027-01-10T09:10:00"),
                stop(1, 13, 3, "2027-01-10T10:00:00", null));

        assertThrows(
                IllegalArgumentException.class,
                () -> stopService.configureScheduleStops(1, stops));

        verify(stopRepository, never()).replaceScheduleStops(1, stops);
    }

    private TrainSchedule schedule(String direction) {
        return new TrainSchedule(
                1,
                5,
                "12345",
                "Test Express",
                "2027-01-10",
                direction,
                "2027-01-10T08:00:00",
                "RETURN".equals(direction) ? 2 : null);
    }

    private List<TrainRouteStation> route() {
        return List.of(
                routeStation(11, 1),
                routeStation(12, 2),
                routeStation(13, 3));
    }

    private TrainRouteStation routeStation(int stationId, int sequence) {
        return new TrainRouteStation(
                sequence,
                5,
                stationId,
                "S" + sequence,
                "Station " + sequence,
                sequence,
                (long) (sequence - 1) * 100);
    }

    private ScheduleStop stop(
            int scheduleId,
            int stationId,
            int sequence,
            String arrival,
            String departure) {

        return new ScheduleStop(
                scheduleId,
                stationId,
                sequence,
                arrival == null ? null : LocalDateTime.parse(arrival),
                departure == null ? null : LocalDateTime.parse(departure));
    }
}