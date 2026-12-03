
package com.reservation.service;

import com.reservation.model.TrainSchedule;
import com.reservation.model.TrainScheduleClass;
import com.reservation.repository.TrainScheduleClassRepository;
import com.reservation.repository.TrainScheduleRepository;
import com.reservation.util.ValidationUtil;

import java.sql.SQLException;
import java.util.List;

public class TrainScheduleClassService {

    private final TrainScheduleClassRepository classRepository;
    private final TrainScheduleRepository scheduleRepository;

    public TrainScheduleClassService() {
        this(
                new TrainScheduleClassRepository(),
                new TrainScheduleRepository());
    }

    public TrainScheduleClassService(
            TrainScheduleClassRepository classRepository,
            TrainScheduleRepository scheduleRepository) {

        if (classRepository == null) {
            throw new IllegalArgumentException(
                    "Schedule class repository cannot be null.");
        }

        if (scheduleRepository == null) {
            throw new IllegalArgumentException(
                    "Schedule repository cannot be null.");
        }

        this.classRepository = classRepository;
        this.scheduleRepository = scheduleRepository;
    }

    // Add a class to an existing train schedule.
    public boolean addScheduleClass(
            int scheduleId,
            String classType,
            int totalSeats,
            double farePerSeat) throws SQLException {

        validateClassDetails(
                scheduleId,
                classType,
                totalSeats,
                totalSeats,
                farePerSeat);

        TrainSchedule schedule = scheduleRepository.getScheduleById(scheduleId);

        if (schedule == null) {
            throw new IllegalArgumentException(
                    "Selected train schedule does not exist.");
        }

        String normalizedClassType = classType.trim().toUpperCase();

        if (classRepository.existsByScheduleIdAndClassType(
                scheduleId,
                normalizedClassType)) {

            throw new IllegalArgumentException(
                    "This class already exists for the selected schedule.");
        }

        TrainScheduleClass scheduleClass = new TrainScheduleClass(
                0,
                scheduleId,
                normalizedClassType,
                totalSeats,
                totalSeats,
                farePerSeat);

        return classRepository.addScheduleClass(scheduleClass);
    }

    // Retrieve all classes belonging to a schedule.
    public List<TrainScheduleClass> getClassesByScheduleId(int scheduleId)
            throws SQLException {

        if (scheduleId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid schedule ID.");
        }

        TrainSchedule schedule = scheduleRepository.getScheduleById(scheduleId);

        if (schedule == null) {
            throw new IllegalArgumentException(
                    "Train schedule does not exist.");
        }

        return classRepository.getClassesByScheduleId(scheduleId);
    }

    // Retrieve a schedule class by its ID.
    public TrainScheduleClass getScheduleClassById(int scheduleClassId)
            throws SQLException {

        if (scheduleClassId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid schedule class ID.");
        }

        return classRepository.getScheduleClassById(scheduleClassId);
    }

    // Update class details.
    public boolean updateScheduleClass(
            int scheduleClassId,
            String classType,
            int totalSeats,
            double farePerSeat) throws SQLException {

        if (scheduleClassId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid schedule class ID.");
        }

        TrainScheduleClass existingClass = classRepository.getScheduleClassById(scheduleClassId);

        if (existingClass == null) {
            throw new IllegalArgumentException(
                    "Schedule class does not exist.");
        }

        int bookedSeats = existingClass.getTotalSeats()
                - existingClass.getAvailableSeats();

        if (totalSeats < bookedSeats) {
            throw new IllegalArgumentException(
                    "Total seats cannot be less than the number of booked seats.");
        }

        int availableSeats = totalSeats - bookedSeats;

        validateClassDetails(
                existingClass.getScheduleId(),
                classType,
                totalSeats,
                availableSeats,
                farePerSeat);

        String normalizedClassType = classType.trim().toUpperCase();

        if (!existingClass.getClassType().equalsIgnoreCase(normalizedClassType)
                && classRepository.existsByScheduleIdAndClassType(
                        existingClass.getScheduleId(),
                        normalizedClassType)) {

            throw new IllegalArgumentException(
                    "This class already exists for the selected schedule.");
        }

        TrainScheduleClass updatedClass = new TrainScheduleClass(
                scheduleClassId,
                existingClass.getScheduleId(),
                normalizedClassType,
                totalSeats,
                availableSeats,
                farePerSeat);

        return classRepository.updateScheduleClass(updatedClass);
    }

    // Delete a schedule class.
    public boolean deleteScheduleClass(int scheduleClassId)
            throws SQLException {

        if (scheduleClassId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid schedule class ID.");
        }

        TrainScheduleClass scheduleClass = classRepository.getScheduleClassById(scheduleClassId);

        if (scheduleClass == null) {
            throw new IllegalArgumentException(
                    "Schedule class does not exist.");
        }

        if (scheduleClass.getAvailableSeats() != scheduleClass.getTotalSeats()) {

            throw new IllegalArgumentException(
                    "Cannot delete a class that has existing bookings.");
        }

        return classRepository.deleteScheduleClass(scheduleClassId);
    }

    // Validate schedule class information.
    private void validateClassDetails(
            int scheduleId,
            String classType,
            int totalSeats,
            int availableSeats,
            double farePerSeat) {

        if (scheduleId <= 0) {
            throw new IllegalArgumentException(
                    "Please select a valid train schedule.");
        }

        if (ValidationUtil.isBlank(classType)) {
            throw new IllegalArgumentException(
                    "Class type is required.");
        }

        if (totalSeats <= 0) {
            throw new IllegalArgumentException(
                    "Total seats must be greater than zero.");
        }

        if (availableSeats < 0 || availableSeats > totalSeats) {
            throw new IllegalArgumentException(
                    "Available seats must be between zero and total seats.");
        }

        if (!Double.isFinite(farePerSeat) || farePerSeat < 0) {
            throw new IllegalArgumentException(
                    "Fare must be a valid non-negative amount.");
        }
    }
}
