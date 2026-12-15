
package com.reservation.service;

import com.reservation.model.ScheduleStop;
import com.reservation.model.TrainRouteStation;
import com.reservation.model.TrainSchedule;
import com.reservation.repository.ScheduleStopRepository;
import com.reservation.repository.TrainRouteStationRepository;
import com.reservation.repository.TrainScheduleRepository;
import com.reservation.util.ValidationUtil;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ScheduleStopService {

    private final ScheduleStopRepository scheduleStopRepository;
    private final TrainScheduleRepository scheduleRepository;
    private final TrainRouteStationRepository routeStationRepository;

    public ScheduleStopService() {
        this(
                new ScheduleStopRepository(),
                new TrainScheduleRepository(),
                new TrainRouteStationRepository());
    }

    public ScheduleStopService(
            ScheduleStopRepository scheduleStopRepository,
            TrainScheduleRepository scheduleRepository,
            TrainRouteStationRepository routeStationRepository) {

        if (scheduleStopRepository == null
                || scheduleRepository == null
                || routeStationRepository == null) {

            throw new IllegalArgumentException(
                    "Repository dependencies cannot be null.");
        }

        this.scheduleStopRepository = scheduleStopRepository;
        this.scheduleRepository = scheduleRepository;
        this.routeStationRepository = routeStationRepository;
    }

    // Add a station stop to a schedule.
    public boolean addScheduleStop(
            int scheduleId,
            int stationId,
            int stopSequence,
            LocalDateTime arrivalDatetime,
            LocalDateTime departureDatetime) throws SQLException {

        if (!ValidationUtil.isValidId(scheduleId)) {
            throw new IllegalArgumentException("Invalid schedule ID.");
        }

        if (!ValidationUtil.isValidId(stationId)) {
            throw new IllegalArgumentException("Invalid station ID.");
        }

        if (stopSequence <= 0) {
            throw new IllegalArgumentException(
                    "Stop sequence must be greater than zero.");
        }

        TrainSchedule schedule = scheduleRepository.getScheduleById(scheduleId);

        if (schedule == null) {
            throw new IllegalArgumentException(
                    "Selected schedule does not exist.");
        }

        List<TrainRouteStation> route = routeStationRepository.getRouteByTrainId(
                schedule.getTrainId());

        if (route.isEmpty()) {
            throw new IllegalArgumentException(
                    "The selected train does not have a configured route.");
        }

        if ("RETURN".equals(schedule.getDirection())) {
            Collections.reverse(route);
        } else if (!"OUTBOUND".equals(schedule.getDirection())) {
            throw new IllegalArgumentException(
                    "Invalid schedule direction.");
        }

        if (stopSequence > route.size()) {
            throw new IllegalArgumentException(
                    "The stop count cannot exceed the train route.");
        }

        boolean isFirstStop = stopSequence == 1;
        boolean isLastStop = stopSequence == route.size();

        // The first station does not have an arrival time.
        if (isFirstStop && arrivalDatetime != null) {
            throw new IllegalArgumentException(
                    "The first station must not have an arrival time.");
        }

        // Every station after the first must have an arrival time.
        if (!isFirstStop && arrivalDatetime == null) {
            throw new IllegalArgumentException(
                    "Arrival time is required for this station.");
        }

        // The final station does not have a departure time.
        if (isLastStop && departureDatetime != null) {
            throw new IllegalArgumentException(
                    "The final station must not have a departure time.");
        }

        // Every station before the final station must have a departure time.
        if (!isLastStop && departureDatetime == null) {
            throw new IllegalArgumentException(
                    "Departure time is required for this station.");
        }

        // Check arrival and departure order when both are available.
        if (arrivalDatetime != null
                && departureDatetime != null
                && departureDatetime.isBefore(arrivalDatetime)) {

            throw new IllegalArgumentException(
                    "Departure cannot be earlier than arrival.");
        }

        TrainRouteStation expectedRouteStation = route.get(stopSequence - 1);

        if (expectedRouteStation.getStationId() != stationId) {
            throw new IllegalArgumentException(
                    "The selected station does not match the expected "
                            + "station in this schedule's route.");
        }

        List<ScheduleStop> existingStops = scheduleStopRepository.getStopsByScheduleId(scheduleId);

        int expectedSequence = existingStops.size() + 1;

        if (stopSequence != expectedSequence) {
            throw new IllegalArgumentException(
                    "Stop sequence must be " + expectedSequence + ".");
        }

        // Arrival must not be earlier than the previous station's departure.
        if (!existingStops.isEmpty()) {

            ScheduleStop previousStop = existingStops.get(existingStops.size() - 1);

            LocalDateTime previousDeparture = previousStop.getDepartureDatetime();

            if (previousDeparture == null) {
                throw new IllegalArgumentException(
                        "The previous station must have a departure time.");
            }

            if (arrivalDatetime.isBefore(previousDeparture)) {
                throw new IllegalArgumentException(
                        "Arrival must not be earlier than the previous "
                                + "station's departure.");
            }
        }

        ScheduleStop scheduleStop = new ScheduleStop(
                scheduleId,
                stationId,
                stopSequence,
                arrivalDatetime,
                departureDatetime);

        return scheduleStopRepository.addScheduleStop(scheduleStop);
    }

    // Validate and replace the complete stop timetable for a schedule.
    public void configureScheduleStops(
            int scheduleId,
            List<ScheduleStop> stops) throws SQLException {

        if (!ValidationUtil.isValidId(scheduleId)) {
            throw new IllegalArgumentException("Invalid schedule ID.");
        }

        TrainSchedule schedule = scheduleRepository.getScheduleById(scheduleId);

        if (schedule == null) {
            throw new IllegalArgumentException(
                    "Selected schedule does not exist.");
        }

        List<TrainRouteStation> route = new ArrayList<>(
                routeStationRepository.getRouteByTrainId(schedule.getTrainId()));

        if (route.size() < 2) {
            throw new IllegalArgumentException(
                    "The selected train must have at least two route stations.");
        }

        if ("RETURN".equals(schedule.getDirection())) {
            Collections.reverse(route);
        } else if (!"OUTBOUND".equals(schedule.getDirection())) {
            throw new IllegalArgumentException("Invalid schedule direction.");
        }

        validateCompleteStopList(schedule, route, stops);
        scheduleStopRepository.replaceScheduleStops(scheduleId, stops);
    }

    private void validateCompleteStopList(
            TrainSchedule schedule,
            List<TrainRouteStation> route,
            List<ScheduleStop> stops) {

        if (stops == null || stops.size() != route.size()) {
            throw new IllegalArgumentException(
                    "Every station on the train route must have a schedule stop.");
        }

        LocalDateTime scheduledDeparture;

        try {
            scheduledDeparture = LocalDateTime.parse(
                    schedule.getDepartureDateTime());
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException(
                    "The schedule departure date-time is invalid.");
        }

        LocalDateTime previousDeparture = null;

        for (int index = 0; index < stops.size(); index++) {

            ScheduleStop stop = stops.get(index);
            TrainRouteStation routeStation = route.get(index);
            int expectedSequence = index + 1;
            boolean firstStop = index == 0;
            boolean finalStop = index == stops.size() - 1;

            if (stop == null
                    || stop.getScheduleId() != schedule.getScheduleId()
                    || stop.getStationId() != routeStation.getStationId()
                    || stop.getStopSequence() != expectedSequence) {

                throw new IllegalArgumentException(
                        "Schedule stop " + expectedSequence
                                + " does not match the train route.");
            }

            LocalDateTime arrival = stop.getArrivalDatetime();
            LocalDateTime departure = stop.getDepartureDatetime();

            if (firstStop && arrival != null) {
                throw new IllegalArgumentException(
                        "The first station must not have an arrival time.");
            }

            if (!firstStop && arrival == null) {
                throw new IllegalArgumentException(
                        "Arrival time is required for station "
                                + expectedSequence + ".");
            }

            if (finalStop && departure != null) {
                throw new IllegalArgumentException(
                        "The final station must not have a departure time.");
            }

            if (!finalStop && departure == null) {
                throw new IllegalArgumentException(
                        "Departure time is required for station "
                                + expectedSequence + ".");
            }

            if (firstStop && !scheduledDeparture.equals(departure)) {
                throw new IllegalArgumentException(
                        "The first station departure must match the schedule departure.");
            }

            if (arrival != null
                    && previousDeparture != null
                    && arrival.isBefore(previousDeparture)) {

                throw new IllegalArgumentException(
                        "Arrival at station " + expectedSequence
                                + " cannot be before the previous departure.");
            }

            if (arrival != null
                    && departure != null
                    && departure.isBefore(arrival)) {

                throw new IllegalArgumentException(
                        "Departure from station " + expectedSequence
                                + " cannot be before its arrival.");
            }

            if (departure != null) {
                previousDeparture = departure;
            }
        }
    }

    // Retrieve all stops for a schedule.
    public List<ScheduleStop> getStopsByScheduleId(int scheduleId)
            throws SQLException {

        if (!ValidationUtil.isValidId(scheduleId)) {
            throw new IllegalArgumentException("Invalid schedule ID.");
        }

        return scheduleStopRepository.getStopsByScheduleId(scheduleId);
    }

    // Retrieve a schedule stop by ID.
    public ScheduleStop getScheduleStopById(int scheduleStopId)
            throws SQLException {

        if (!ValidationUtil.isValidId(scheduleStopId)) {
            throw new IllegalArgumentException(
                    "Invalid schedule stop ID.");
        }

        return scheduleStopRepository.getScheduleStopById(
                scheduleStopId);
    }
}