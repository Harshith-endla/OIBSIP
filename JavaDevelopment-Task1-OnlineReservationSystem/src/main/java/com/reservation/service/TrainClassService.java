
package com.reservation.service;

import com.reservation.model.Train;
import com.reservation.model.TrainClass;
import com.reservation.repository.TrainClassRepository;
import com.reservation.repository.TrainRepository;
import com.reservation.util.ValidationUtil;

import java.sql.SQLException;
import java.util.List;
import java.util.Set;

public class TrainClassService {

    private static final Set<String> VALID_CLASS_TYPES = Set.of(
            "1A", "2A", "3A", "3E", "SL", "CC",
            "EC", "2S", "FC", "EA", "EV", "VS");

    private final TrainClassRepository trainClassRepository;
    private final TrainRepository trainRepository;
    private final TrainClassSeatService seatService;

    public TrainClassService() {
        this(
                new TrainClassRepository(),
                new TrainRepository(),
                new TrainClassSeatService());
    }

    public TrainClassService(
            TrainClassRepository trainClassRepository,
            TrainRepository trainRepository) {

        this(
                trainClassRepository,
                trainRepository,
                new TrainClassSeatService());
    }

    public TrainClassService(
            TrainClassRepository trainClassRepository,
            TrainRepository trainRepository,
            TrainClassSeatService seatService) {

        if (trainClassRepository == null) {
            throw new IllegalArgumentException(
                    "Train class repository cannot be null.");
        }

        if (trainRepository == null) {
            throw new IllegalArgumentException(
                    "Train repository cannot be null.");
        }

        if (seatService == null) {
            throw new IllegalArgumentException(
                    "Train class seat service cannot be null.");
        }

        this.trainClassRepository = trainClassRepository;
        this.trainRepository = trainRepository;
        this.seatService = seatService;
    }

    // Add a class configuration and generate its physical seats.
    public boolean addTrainClass(
            int trainId,
            String classType,
            int totalSeats,
            long farePerKmPaise) throws SQLException {

        String normalizedClassType = validateClassDetails(
                trainId,
                classType,
                totalSeats,
                farePerKmPaise);

        Train train = trainRepository.getTrainById(trainId);

        if (train == null) {
            throw new IllegalArgumentException(
                    "Selected train does not exist.");
        }

        if (trainClassRepository.existsByTrainIdAndClassType(
                trainId, normalizedClassType)) {

            throw new IllegalArgumentException(
                    "This class type is already configured for the selected train.");
        }

        TrainClass trainClass = new TrainClass(
                trainId,
                normalizedClassType,
                totalSeats,
                farePerKmPaise);

        boolean added = trainClassRepository.addTrainClass(trainClass);

        if (!added) {
            return false;
        }

        TrainClass savedClass = null;

        List<TrainClass> trainClasses = trainClassRepository.getTrainClassesByTrainId(trainId);

        for (TrainClass existingClass : trainClasses) {

            if (existingClass.getClassType()
                    .equals(normalizedClassType)) {

                savedClass = existingClass;
                break;
            }
        }

        if (savedClass == null) {
            throw new SQLException(
                    "Train class was saved, but its ID could not be retrieved.");
        }

        seatService.generateSeats(savedClass.getTrainClassId());

        return true;
    }

    // Retrieve all train class configurations.
    public List<TrainClass> getAllTrainClasses()
            throws SQLException {

        return trainClassRepository.getAllTrainClasses();
    }

    // Retrieve class configurations for a particular train.
    public List<TrainClass> getTrainClassesByTrainId(int trainId)
            throws SQLException {

        if (!ValidationUtil.isValidId(trainId)) {
            throw new IllegalArgumentException(
                    "Invalid train ID.");
        }

        Train train = trainRepository.getTrainById(trainId);

        if (train == null) {
            throw new IllegalArgumentException(
                    "Selected train does not exist.");
        }

        return trainClassRepository.getTrainClassesByTrainId(trainId);
    }

    // Retrieve one class configuration using its ID.
    public TrainClass getTrainClassById(int trainClassId)
            throws SQLException {

        if (!ValidationUtil.isValidId(trainClassId)) {
            throw new IllegalArgumentException(
                    "Invalid train class ID.");
        }

        return trainClassRepository.getTrainClassById(trainClassId);
    }

    // Update an existing train class configuration.
    public boolean updateTrainClass(
            int trainClassId,
            int trainId,
            String classType,
            int totalSeats,
            long farePerKmPaise) throws SQLException {

        if (!ValidationUtil.isValidId(trainClassId)) {
            throw new IllegalArgumentException(
                    "Invalid train class ID.");
        }

        String normalizedClassType = validateClassDetails(
                trainId,
                classType,
                totalSeats,
                farePerKmPaise);

        TrainClass existingClass = trainClassRepository.getTrainClassById(trainClassId);

        if (existingClass == null) {
            throw new IllegalArgumentException(
                    "Train class configuration does not exist.");
        }

        Train train = trainRepository.getTrainById(trainId);

        if (train == null) {
            throw new IllegalArgumentException(
                    "Selected train does not exist.");
        }

        if (trainClassRepository
                .existsByTrainIdAndClassTypeExcludingId(
                        trainId,
                        normalizedClassType,
                        trainClassId)) {

            throw new IllegalArgumentException(
                    "Another class configuration already uses this class type for the selected train.");
        }

        TrainClass updatedClass = new TrainClass(
                trainClassId,
                trainId,
                normalizedClassType,
                totalSeats,
                farePerKmPaise);

        return trainClassRepository.updateTrainClass(updatedClass);
    }

    // Delete a train class configuration.
    public boolean deleteTrainClass(int trainClassId)
            throws SQLException {

        if (!ValidationUtil.isValidId(trainClassId)) {
            throw new IllegalArgumentException(
                    "Invalid train class ID.");
        }

        TrainClass trainClass = trainClassRepository.getTrainClassById(trainClassId);

        if (trainClass == null) {
            throw new IllegalArgumentException(
                    "Train class configuration does not exist.");
        }

        return trainClassRepository.deleteTrainClass(trainClassId);
    }

    // Validate train class details.
    private String validateClassDetails(
            int trainId,
            String classType,
            int totalSeats,
            long farePerKmPaise) {

        if (!ValidationUtil.isValidId(trainId)) {
            throw new IllegalArgumentException(
                    "Please select a valid train.");
        }

        if (ValidationUtil.isBlank(classType)) {
            throw new IllegalArgumentException(
                    "Class type is required.");
        }

        String normalizedClassType = classType.trim().toUpperCase();

        if (!VALID_CLASS_TYPES.contains(normalizedClassType)) {
            throw new IllegalArgumentException(
                    "Invalid class type. Select a supported train class.");
        }

        if (totalSeats <= 0) {
            throw new IllegalArgumentException(
                    "Total seats must be greater than zero.");
        }

        if (farePerKmPaise < 0) {
            throw new IllegalArgumentException(
                    "Fare per kilometre cannot be negative.");
        }

        return normalizedClassType;
    }
}
