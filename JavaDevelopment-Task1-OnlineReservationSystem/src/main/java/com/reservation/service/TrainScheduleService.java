
package com.reservation.service;

import com.reservation.model.Train;
import com.reservation.model.TrainSchedule;
import com.reservation.repository.TrainRepository;
import com.reservation.repository.TrainScheduleRepository;
import com.reservation.util.ValidationUtil;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.List;

public class TrainScheduleService {

        private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("uuuu-MM-dd")
                        .withResolverStyle(ResolverStyle.STRICT);

        private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

        private static final String OUTBOUND = "OUTBOUND";
        private static final String RETURN = "RETURN";

        private final TrainScheduleRepository scheduleRepository;
        private final TrainRepository trainRepository;

        public TrainScheduleService() {
                this(new TrainScheduleRepository(), new TrainRepository());
        }

        public TrainScheduleService(
                        TrainScheduleRepository scheduleRepository,
                        TrainRepository trainRepository) {

                if (scheduleRepository == null) {
                        throw new IllegalArgumentException(
                                        "Schedule repository cannot be null.");
                }

                if (trainRepository == null) {
                        throw new IllegalArgumentException(
                                        "Train repository cannot be null.");
                }

                this.scheduleRepository = scheduleRepository;
                this.trainRepository = trainRepository;
        }

        // Add a new train schedule after validation.
        public boolean addSchedule(
                        int trainId,
                        String serviceDate,
                        String direction,
                        String departureDateTime,
                        Integer returnOfScheduleId) throws SQLException {

                String formattedDirection = validateScheduleDetails(
                                trainId,
                                serviceDate,
                                direction,
                                departureDateTime,
                                returnOfScheduleId);

                Train train = trainRepository.getTrainById(trainId);

                if (train == null) {
                        throw new IllegalArgumentException(
                                        "Selected train does not exist.");
                }

                String formattedServiceDate = serviceDate.trim();

                validateReturnReference(
                                trainId,
                                formattedDirection,
                                returnOfScheduleId,
                                null,
                                departureDateTime.trim());

                if (scheduleRepository.existsByTrainIdAndServiceDateAndDirection(
                                trainId,
                                formattedServiceDate,
                                formattedDirection)) {

                        throw new IllegalArgumentException(
                                        "A schedule for this train, date and direction already exists.");
                }

                TrainSchedule schedule = new TrainSchedule(
                                0,
                                trainId,
                                train.getTrainNumber(),
                                train.getTrainName(),
                                formattedServiceDate,
                                formattedDirection,
                                departureDateTime.trim(),
                                returnOfScheduleId);

                return scheduleRepository.addSchedule(schedule);
        }

        // Retrieve all train schedules.
        public List<TrainSchedule> getAllSchedules()
                        throws SQLException {

                return scheduleRepository.getAllSchedules();
        }

        // Retrieve upcoming schedules for booking.
        // Seat availability must be checked separately.
        public List<TrainSchedule> getAvailableSchedulesForBooking()
                        throws SQLException {

                return scheduleRepository.getAvailableSchedulesForBooking();
        }

        // Retrieve only complete outbound schedules that can accept a return.
        public List<TrainSchedule> getCompletedOutboundSchedulesForReturn(
                        int trainId) throws SQLException {

                if (!ValidationUtil.isValidId(trainId)) {
                        throw new IllegalArgumentException("Invalid train ID.");
                }

                return scheduleRepository
                                .getCompletedOutboundSchedulesByTrainId(trainId);
        }

        // Retrieve a schedule by ID.
        public TrainSchedule getScheduleById(int scheduleId)
                        throws SQLException {

                if (!ValidationUtil.isValidId(scheduleId)) {
                        throw new IllegalArgumentException(
                                        "Invalid schedule ID.");
                }

                return scheduleRepository.getScheduleById(scheduleId);
        }

        // Update an existing train schedule.
        public boolean updateSchedule(
                        int scheduleId,
                        int trainId,
                        String serviceDate,
                        String direction,
                        String departureDateTime,
                        Integer returnOfScheduleId) throws SQLException {

                if (!ValidationUtil.isValidId(scheduleId)) {
                        throw new IllegalArgumentException(
                                        "Invalid schedule ID.");
                }

                String formattedDirection = validateScheduleDetails(
                                trainId,
                                serviceDate,
                                direction,
                                departureDateTime,
                                returnOfScheduleId);

                TrainSchedule existingSchedule = scheduleRepository.getScheduleById(scheduleId);

                if (existingSchedule == null) {
                        throw new IllegalArgumentException(
                                        "Schedule does not exist.");
                }

                Train train = trainRepository.getTrainById(trainId);

                if (train == null) {
                        throw new IllegalArgumentException(
                                        "Selected train does not exist.");
                }

                validateReturnReference(
                                trainId,
                                formattedDirection,
                                returnOfScheduleId,
                                scheduleId,
                                departureDateTime.trim());

                String formattedServiceDate = serviceDate.trim();

                if (scheduleRepository
                                .existsByTrainIdAndServiceDateAndDirectionExcludingSchedule(
                                                trainId,
                                                formattedServiceDate,
                                                formattedDirection,
                                                scheduleId)) {

                        throw new IllegalArgumentException(
                                        "Another schedule for this train, date and direction already exists.");
                }

                TrainSchedule updatedSchedule = new TrainSchedule(
                                scheduleId,
                                trainId,
                                train.getTrainNumber(),
                                train.getTrainName(),
                                formattedServiceDate,
                                formattedDirection,
                                departureDateTime.trim(),
                                returnOfScheduleId);

                return scheduleRepository.updateSchedule(updatedSchedule);
        }

        // Delete a schedule.
        public boolean deleteSchedule(int scheduleId)
                        throws SQLException {

                if (!ValidationUtil.isValidId(scheduleId)) {
                        throw new IllegalArgumentException(
                                        "Invalid schedule ID.");
                }

                TrainSchedule schedule = scheduleRepository.getScheduleById(scheduleId);

                if (schedule == null) {
                        throw new IllegalArgumentException(
                                        "Schedule does not exist.");
                }

                return scheduleRepository.deleteSchedule(scheduleId);
        }

        // Validate schedule details.
        private String validateScheduleDetails(
                        int trainId,
                        String serviceDate,
                        String direction,
                        String departureDateTime,
                        Integer returnOfScheduleId) {

                if (!ValidationUtil.isValidId(trainId)) {
                        throw new IllegalArgumentException(
                                        "Please select a valid train.");
                }

                if (ValidationUtil.isBlank(serviceDate)
                                || ValidationUtil.isBlank(direction)
                                || ValidationUtil.isBlank(departureDateTime)) {

                        throw new IllegalArgumentException(
                                        "Service date, direction and departure date-time are required.");
                }

                validateDate(serviceDate.trim());

                validateDateTime(
                                departureDateTime.trim(),
                                serviceDate.trim());

                String formattedDirection = direction.trim().toUpperCase();

                if (!OUTBOUND.equals(formattedDirection)
                                && !RETURN.equals(formattedDirection)) {

                        throw new IllegalArgumentException(
                                        "Direction must be OUTBOUND or RETURN.");
                }

                if (OUTBOUND.equals(formattedDirection)
                                && returnOfScheduleId != null) {

                        throw new IllegalArgumentException(
                                        "An OUTBOUND schedule cannot reference a return schedule.");
                }

                if (RETURN.equals(formattedDirection)
                                && (returnOfScheduleId == null
                                                || !ValidationUtil.isValidId(returnOfScheduleId))) {

                        throw new IllegalArgumentException(
                                        "A RETURN schedule must reference a valid outbound schedule.");
                }

                return formattedDirection;
        }

        // Validate the service date.
        private void validateDate(String serviceDate) {

                try {
                        LocalDate.parse(serviceDate, DATE_FORMATTER);
                } catch (DateTimeParseException exception) {
                        throw new IllegalArgumentException(
                                        "Service date must be a valid date in yyyy-MM-dd format.");
                }
        }

        // Validate ISO local date-time and ensure its date matches serviceDate.
        private void validateDateTime(
                        String departureDateTime,
                        String serviceDate) {

                try {
                        LocalDateTime parsedDateTime = LocalDateTime.parse(
                                        departureDateTime,
                                        DATE_TIME_FORMATTER);

                        LocalDate parsedServiceDate = LocalDate.parse(serviceDate, DATE_FORMATTER);

                        if (!parsedDateTime.toLocalDate().equals(parsedServiceDate)) {
                                throw new IllegalArgumentException(
                                                "Departure date-time must match the service date.");
                        }

                } catch (DateTimeParseException exception) {
                        throw new IllegalArgumentException(
                                        "Departure date-time must use ISO format, "
                                                        + "for example 2026-12-08T08:30:00.");
                }
        }

        // Verify that a RETURN schedule references an outbound schedule
        // belonging to the same train.
        private void validateReturnReference(
                        int trainId,
                        String direction,
                        Integer returnOfScheduleId,
                        Integer currentScheduleId,
                        String returnDepartureDateTime) throws SQLException {

                if (!RETURN.equals(direction)) {
                        return;
                }

                if (returnOfScheduleId == null
                                || (currentScheduleId != null
                                                && returnOfScheduleId.equals(currentScheduleId))) {

                        throw new IllegalArgumentException(
                                        "Invalid outbound schedule reference.");
                }

                TrainSchedule outboundSchedule = scheduleRepository.getScheduleById(returnOfScheduleId);

                if (outboundSchedule == null
                                || !OUTBOUND.equals(outboundSchedule.getDirection())
                                || outboundSchedule.getTrainId() != trainId) {

                        throw new IllegalArgumentException(
                                        "The selected return schedule must reference "
                                                        + "an existing OUTBOUND schedule for the same train.");
                }

                boolean completedOutbound = scheduleRepository
                                .getCompletedOutboundSchedulesByTrainId(trainId)
                                .stream()
                                .anyMatch(schedule -> schedule.getScheduleId() == returnOfScheduleId);

                if (!completedOutbound) {
                        throw new IllegalArgumentException(
                                        "Configure every stop and the terminal arrival time "
                                                        + "for the outbound schedule before creating its return.");
                }

                LocalDateTime terminalArrival = scheduleRepository
                                .getTerminalArrivalDateTime(returnOfScheduleId);

                if (terminalArrival == null) {
                        throw new IllegalArgumentException(
                                        "The outbound schedule must have a terminal arrival time.");
                }

                LocalDateTime returnDeparture = LocalDateTime.parse(
                                returnDepartureDateTime,
                                DATE_TIME_FORMATTER);

                LocalDateTime earliestReturnDeparture = terminalArrival.plusHours(2);

                if (returnDeparture.isBefore(earliestReturnDeparture)) {
                        throw new IllegalArgumentException(
                                        "The return journey must depart at or after "
                                                        + earliestReturnDeparture.format(DATE_TIME_FORMATTER)
                                                        + ", at least two hours after the outbound arrival.");
                }
        }
}