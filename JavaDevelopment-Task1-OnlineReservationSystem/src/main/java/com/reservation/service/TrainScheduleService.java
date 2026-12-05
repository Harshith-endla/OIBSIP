
package com.reservation.service;

import com.reservation.model.Train;
import com.reservation.model.TrainSchedule;
import com.reservation.repository.TrainRepository;
import com.reservation.repository.TrainScheduleRepository;
import com.reservation.util.ValidationUtil;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.List;

public class TrainScheduleService {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("uuuu-MM-dd")
            .withResolverStyle(ResolverStyle.STRICT);

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm")
            .withResolverStyle(ResolverStyle.STRICT);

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
            String journeyDate,
            String departureTime,
            String arrivalTime) throws SQLException {

        validateScheduleDetails(
                trainId,
                journeyDate,
                departureTime,
                arrivalTime);

        Train train = trainRepository.getTrainById(trainId);

        if (train == null) {
            throw new IllegalArgumentException(
                    "Selected train does not exist.");
        }

        String formattedJourneyDate = journeyDate.trim();

        // Prevent duplicate schedules for the same train and journey date.
        if (scheduleRepository.existsByTrainIdAndJourneyDate(
                trainId,
                formattedJourneyDate)) {

            throw new IllegalArgumentException(
                    "A schedule for this train already exists on the selected journey date.");
        }

        TrainSchedule schedule = new TrainSchedule(
                0,
                trainId,
                train.getTrainNumber(),
                train.getTrainName(),
                formattedJourneyDate,
                departureTime.trim(),
                arrivalTime.trim());

        return scheduleRepository.addSchedule(schedule);
    }

    // Retrieve all train schedules.
    public List<TrainSchedule> getAllSchedules() throws SQLException {
        return scheduleRepository.getAllSchedules();
    }

    // Retrieve future schedules with at least one available class.
    public List<TrainSchedule> getAvailableSchedulesForBooking()
            throws SQLException {

        return scheduleRepository.getAvailableSchedulesForBooking();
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
            String journeyDate,
            String departureTime,
            String arrivalTime) throws SQLException {

        if (!ValidationUtil.isValidId(scheduleId)) {
            throw new IllegalArgumentException(
                    "Invalid schedule ID.");
        }

        validateScheduleDetails(
                trainId,
                journeyDate,
                departureTime,
                arrivalTime);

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

        String formattedJourneyDate = journeyDate.trim();

        // Prevent conflicts with another schedule during an update.
        if (scheduleRepository.existsByTrainIdAndJourneyDateExcludingSchedule(
                trainId,
                formattedJourneyDate,
                scheduleId)) {

            throw new IllegalArgumentException(
                    "Another schedule for this train already exists on the selected journey date.");
        }

        TrainSchedule updatedSchedule = new TrainSchedule(
                scheduleId,
                trainId,
                train.getTrainNumber(),
                train.getTrainName(),
                formattedJourneyDate,
                departureTime.trim(),
                arrivalTime.trim());

        return scheduleRepository.updateSchedule(updatedSchedule);
    }

    // Delete a schedule.
    public boolean deleteSchedule(int scheduleId) throws SQLException {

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

    // Validate schedule information.
    private void validateScheduleDetails(
            int trainId,
            String journeyDate,
            String departureTime,
            String arrivalTime) {

        if (!ValidationUtil.isValidId(trainId)) {
            throw new IllegalArgumentException(
                    "Please select a valid train.");
        }

        if (ValidationUtil.isBlank(journeyDate)
                || ValidationUtil.isBlank(departureTime)
                || ValidationUtil.isBlank(arrivalTime)) {

            throw new IllegalArgumentException(
                    "Journey date and both timings are required.");
        }

        validateDate(journeyDate.trim());
        validateTime(departureTime.trim(), "Departure");
        validateTime(arrivalTime.trim(), "Arrival");
    }

    // Validate the exact date format (yyyy-MM-dd) and calendar date.
    private void validateDate(String journeyDate) {

        try {
            LocalDate.parse(journeyDate, DATE_FORMATTER);
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException(
                    "Journey date must be a valid date in yyyy-MM-dd format.");
        }
    }

    // Validate the exact 24-hour time format (HH:mm).
    private void validateTime(String time, String fieldName) {

        try {
            LocalTime.parse(time, TIME_FORMATTER);
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException(
                    fieldName + " time must be a valid time in HH:mm format.");
        }
    }
}
