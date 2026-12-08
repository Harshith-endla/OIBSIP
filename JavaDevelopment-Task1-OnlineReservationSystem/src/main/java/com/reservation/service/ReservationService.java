
package com.reservation.service;

import com.reservation.constants.UserRole;
import com.reservation.model.Reservation;
import com.reservation.model.ReservationPassenger;
import com.reservation.model.ScheduleStop;
import com.reservation.model.TrainClass;
import com.reservation.model.TrainRouteStation;
import com.reservation.model.TrainSchedule;
import com.reservation.model.User;
import com.reservation.repository.ReservationRepository;
import com.reservation.util.ValidationUtil;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class ReservationService {

        private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");

        private final ReservationRepository reservationRepository;
        private final TrainScheduleService scheduleService;
        private final TrainClassService trainClassService;
        private final ScheduleStopService scheduleStopService;
        private final TrainRouteStationService routeStationService;

        public ReservationService() {
                this(
                                new ReservationRepository(),
                                new TrainScheduleService(),
                                new TrainClassService(),
                                new ScheduleStopService(),
                                new TrainRouteStationService());
        }

        public ReservationService(
                        ReservationRepository reservationRepository) {

                this(
                                reservationRepository,
                                new TrainScheduleService(),
                                new TrainClassService(),
                                new ScheduleStopService(),
                                new TrainRouteStationService());
        }

        public ReservationService(
                        ReservationRepository reservationRepository,
                        TrainScheduleService scheduleService,
                        TrainClassService trainClassService,
                        ScheduleStopService scheduleStopService,
                        TrainRouteStationService routeStationService) {

                if (reservationRepository == null
                                || scheduleService == null
                                || trainClassService == null
                                || scheduleStopService == null
                                || routeStationService == null) {

                        throw new IllegalArgumentException(
                                        "Reservation service dependencies cannot be null.");
                }

                this.reservationRepository = reservationRepository;
                this.scheduleService = scheduleService;
                this.trainClassService = trainClassService;
                this.scheduleStopService = scheduleStopService;
                this.routeStationService = routeStationService;
        }

        // Creates a reservation using a schedule, class and journey segment.
        public Reservation createReservation(
                        User user,
                        int scheduleId,
                        int trainClassId,
                        int boardingStationId,
                        int destinationStationId,
                        List<ReservationPassenger> passengers)
                        throws SQLException {

                validateBookingRequest(
                                user,
                                scheduleId,
                                trainClassId,
                                boardingStationId,
                                destinationStationId,
                                passengers);

                TrainSchedule schedule = scheduleService.getScheduleById(scheduleId);

                if (schedule == null) {
                        throw new IllegalArgumentException(
                                        "Selected train schedule does not exist.");
                }

                LocalDate serviceDate;

                try {
                        serviceDate = LocalDate.parse(schedule.getServiceDate());
                } catch (DateTimeParseException exception) {
                        throw new IllegalArgumentException(
                                        "Invalid service date in train schedule.");
                }

                if (serviceDate.isBefore(LocalDate.now())) {
                        throw new IllegalArgumentException(
                                        "Cannot book tickets for a past journey date.");
                }

                TrainClass trainClass = trainClassService.getTrainClassById(trainClassId);

                if (trainClass == null) {
                        throw new IllegalArgumentException(
                                        "Selected train class does not exist.");
                }

                if (trainClass.getTrainId() != schedule.getTrainId()) {
                        throw new IllegalArgumentException(
                                        "Selected class does not belong to this train.");
                }

                List<ScheduleStop> stops = scheduleStopService.getStopsByScheduleId(scheduleId);

                ScheduleStop boardingStop = findStop(
                                stops, boardingStationId);

                ScheduleStop destinationStop = findStop(
                                stops, destinationStationId);

                if (boardingStop == null || destinationStop == null) {
                        throw new IllegalArgumentException(
                                        "Boarding and destination stations must belong "
                                                        + "to the selected schedule.");
                }

                if (destinationStop.getStopSequence() <= boardingStop.getStopSequence()) {

                        throw new IllegalArgumentException(
                                        "Destination must be after the boarding station.");
                }

                int distanceKm = calculateJourneyDistance(
                                schedule.getTrainId(),
                                boardingStationId,
                                destinationStationId);

                List<ReservationPassenger> validatedPassengers = validatePassengers(passengers, scheduleId,
                                trainClassId);

                int passengerCount = validatedPassengers.size();

                long totalFarePaise;

                try {
                        totalFarePaise = Math.multiplyExact(
                                        Math.multiplyExact(
                                                        (long) distanceKm,
                                                        trainClass.getFarePerKmPaise()),
                                        (long) passengerCount);

                } catch (ArithmeticException exception) {
                        throw new IllegalArgumentException(
                                        "The calculated reservation fare exceeds "
                                                        + "the supported amount.");
                }

                String pnr = generatePnr();
                String bookingDate = LocalDate.now().toString();

                String departureTime = getStopTime(
                                boardingStop, true);

                String arrivalTime = getStopTime(
                                destinationStop, false);

                Reservation reservation = new Reservation(
                                pnr,
                                user.getUserId(),
                                scheduleId,
                                trainClassId,
                                boardingStationId,
                                destinationStationId,
                                bookingDate,
                                passengerCount,
                                distanceKm,
                                totalFarePaise,
                                "BOOKED");

                // Persist the reservation and passengers.
                // The repository handles seat allocation transactionally.
                boolean created = reservationRepository.createReservation(
                                reservation,
                                validatedPassengers);

                if (!created) {
                        throw new SQLException(
                                        "Unable to complete the reservation.");
                }

                // Return a reservation populated with display information.
                return new Reservation(
                                0,
                                pnr,
                                user.getUserId(),
                                scheduleId,
                                trainClassId,
                                boardingStationId,
                                destinationStationId,
                                bookingDate,
                                passengerCount,
                                distanceKm,
                                totalFarePaise,
                                "BOOKED",
                                getPassengerNames(validatedPassengers),
                                schedule.getTrainNumber(),
                                schedule.getTrainName(),
                                trainClass.getClassType(),
                                boardingStop.getStationName(),
                                destinationStop.getStationName(),
                                schedule.getServiceDate(),
                                departureTime,
                                arrivalTime);
        }

        // Validates the main booking request.
        private void validateBookingRequest(
                        User user,
                        int scheduleId,
                        int trainClassId,
                        int boardingStationId,
                        int destinationStationId,
                        List<ReservationPassenger> passengers) {

                if (user == null
                                || !ValidationUtil.isValidId(user.getUserId())) {

                        throw new IllegalArgumentException(
                                        "A valid logged-in user is required.");
                }

                if (!UserRole.USER.equals(user.getRole())) {
                        throw new IllegalArgumentException(
                                        "Only registered users can book tickets.");
                }

                if (!ValidationUtil.isValidId(scheduleId)) {
                        throw new IllegalArgumentException(
                                        "Please select a valid train schedule.");
                }

                if (!ValidationUtil.isValidId(trainClassId)) {
                        throw new IllegalArgumentException(
                                        "Please select a valid train class.");
                }

                if (!ValidationUtil.isValidId(boardingStationId)
                                || !ValidationUtil.isValidId(destinationStationId)) {

                        throw new IllegalArgumentException(
                                        "Please select valid boarding and destination stations.");
                }

                if (boardingStationId == destinationStationId) {
                        throw new IllegalArgumentException(
                                        "Boarding and destination stations cannot be the same.");
                }

                if (passengers == null
                                || passengers.isEmpty()
                                || passengers.size() > 7) {

                        throw new IllegalArgumentException(
                                        "A reservation must contain between 1 and 7 passengers.");
                }
        }

        // Finds a station's stop in the selected schedule.
        private ScheduleStop findStop(
                        List<ScheduleStop> stops,
                        int stationId) {

                for (ScheduleStop stop : stops) {
                        if (stop.getStationId() == stationId) {
                                return stop;
                        }
                }

                return null;
        }

        // Calculates the distance between two stations using the train route.
        private int calculateJourneyDistance(
                        int trainId,
                        int boardingStationId,
                        int destinationStationId) throws SQLException {

                List<TrainRouteStation> route = routeStationService.getRouteByTrainId(trainId);

                TrainRouteStation boardingRouteStation = null;
                TrainRouteStation destinationRouteStation = null;

                for (TrainRouteStation routeStation : route) {

                        if (routeStation.getStationId() == boardingStationId) {
                                boardingRouteStation = routeStation;
                        }

                        if (routeStation.getStationId() == destinationStationId) {
                                destinationRouteStation = routeStation;
                        }
                }

                if (boardingRouteStation == null
                                || destinationRouteStation == null) {

                        throw new IllegalArgumentException(
                                        "Selected stations are not configured "
                                                        + "in the train's route.");
                }

                BigDecimal boardingDistance = new BigDecimal(
                                String.valueOf(
                                                boardingRouteStation.getDistanceFromStartKm()));

                BigDecimal destinationDistance = new BigDecimal(
                                String.valueOf(
                                                destinationRouteStation.getDistanceFromStartKm()));

                try {
                        int distance = destinationDistance
                                        .subtract(boardingDistance)
                                        .abs()
                                        .intValueExact();

                        if (distance <= 0) {
                                throw new IllegalArgumentException(
                                                "Journey distance must be greater than zero.");
                        }

                        return distance;

                } catch (ArithmeticException exception) {
                        throw new IllegalArgumentException(
                                        "Journey distance must be a whole number of kilometres.");
                }
        }

        // Returns the relevant time at a schedule stop.
        private String getStopTime(
                        ScheduleStop stop,
                        boolean departure) {

                LocalDateTime dateTime = departure
                                ? stop.getDepartureDatetime()
                                : stop.getArrivalDatetime();

                if (dateTime == null) {
                        dateTime = departure
                                        ? stop.getArrivalDatetime()
                                        : stop.getDepartureDatetime();
                }

                if (dateTime == null) {
                        throw new IllegalArgumentException(
                                        "Schedule stop is missing its required time.");
                }

                return dateTime.format(TIME_FORMATTER);
        }

        // Validates and normalizes passenger details.
        private List<ReservationPassenger> validatePassengers(
                        List<ReservationPassenger> passengers,
                        int scheduleId,
                        int trainClassId) {

                List<ReservationPassenger> validatedPassengers = new ArrayList<>();

                for (ReservationPassenger passenger : passengers) {

                        if (passenger == null) {
                                throw new IllegalArgumentException(
                                                "Passenger details cannot be empty.");
                        }

                        String name = passenger.getPassengerName();

                        if (ValidationUtil.isBlank(name)) {
                                throw new IllegalArgumentException(
                                                "Passenger name is required.");
                        }

                        String dateOfBirth = passenger.getDateOfBirth();

                        if (ValidationUtil.isBlank(dateOfBirth)) {
                                throw new IllegalArgumentException(
                                                "Passenger date of birth is required.");
                        }

                        LocalDate birthDate;

                        try {
                                birthDate = LocalDate.parse(dateOfBirth.trim());
                        } catch (DateTimeParseException exception) {
                                throw new IllegalArgumentException(
                                                "Date of birth must be in yyyy-MM-dd format.");
                        }

                        if (birthDate.isAfter(LocalDate.now())) {
                                throw new IllegalArgumentException(
                                                "Date of birth cannot be in the future.");
                        }

                        String gender = passenger.getGender();

                        if (ValidationUtil.isBlank(gender)) {
                                throw new IllegalArgumentException(
                                                "Passenger gender is required.");
                        }

                        gender = gender.trim().toUpperCase(Locale.ROOT);

                        if (!gender.equals("MALE")
                                        && !gender.equals("FEMALE")
                                        && !gender.equals("OTHER")) {

                                throw new IllegalArgumentException(
                                                "Gender must be MALE, FEMALE, or OTHER.");
                        }

                        validatedPassengers.add(
                                        new ReservationPassenger(
                                                        0,
                                                        0,
                                                        scheduleId,
                                                        trainClassId,
                                                        name.trim(),
                                                        birthDate.toString(),
                                                        gender,
                                                        null));
                }

                return validatedPassengers;
        }

        // Joins passenger names for the reservation display.
        private String getPassengerNames(
                        List<ReservationPassenger> passengers) {

                List<String> names = new ArrayList<>();

                for (ReservationPassenger passenger : passengers) {
                        names.add(passenger.getPassengerName());
                }

                return String.join(", ", names);
        }

        // Generates a unique booking reference.
        private String generatePnr() {

                return "PNR" + UUID.randomUUID()
                                .toString()
                                .replace("-", "")
                                .substring(0, 12)
                                .toUpperCase(Locale.ROOT);
        }

        // Retrieves all reservations for the administrator.
        public List<Reservation> getAllReservations()
                        throws SQLException {

                return reservationRepository.getAllReservations();
        }

        // Retrieves reservations belonging to a user.
        public List<Reservation> getReservationsByUserId(int userId)
                        throws SQLException {

                if (!ValidationUtil.isValidId(userId)) {
                        throw new IllegalArgumentException(
                                        "A valid user ID is required.");
                }

                return reservationRepository.getReservationsByUserId(userId);
        }

        // Retrieves passenger details for a reservation.
        public List<ReservationPassenger> getPassengersByReservationId(
                        int reservationId) throws SQLException {

                if (!ValidationUtil.isValidId(reservationId)) {
                        throw new IllegalArgumentException(
                                        "A valid reservation ID is required.");
                }

                return reservationRepository.getPassengersByReservationId(
                                reservationId);
        }

        // Cancels a reservation belonging to the logged-in user.
        public boolean cancelReservation(
                        User user,
                        int reservationId) throws SQLException {

                if (user == null
                                || !ValidationUtil.isValidId(user.getUserId())) {

                        throw new IllegalArgumentException(
                                        "A valid logged-in user is required.");
                }

                if (!UserRole.USER.equals(user.getRole())) {
                        throw new IllegalArgumentException(
                                        "Only registered users can cancel reservations.");
                }

                if (!ValidationUtil.isValidId(reservationId)) {
                        throw new IllegalArgumentException(
                                        "A valid reservation ID is required.");
                }

                return reservationRepository.cancelReservation(
                                reservationId,
                                user.getUserId());
        }
}
