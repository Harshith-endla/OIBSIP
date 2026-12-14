
package com.reservation.service;

import com.reservation.database.DatabaseConnection;
import com.reservation.model.Train;
import com.reservation.model.TrainClass;
import com.reservation.repository.TrainClassRepository;
import com.reservation.repository.TrainRepository;
import com.reservation.util.ValidationUtil;

import java.sql.Connection;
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
    private final ConnectionProvider connectionProvider;

    @FunctionalInterface
    public interface ConnectionProvider {
        Connection getConnection() throws SQLException;
    }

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
        this(
                trainClassRepository,
                trainRepository,
                seatService,
                DatabaseConnection::getConnection);
    }

    public TrainClassService(
            TrainClassRepository trainClassRepository,
            TrainRepository trainRepository,
            TrainClassSeatService seatService,
            ConnectionProvider connectionProvider) {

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
        if (connectionProvider == null) {
            throw new IllegalArgumentException(
                    "Connection provider cannot be null.");
        }

        this.trainClassRepository = trainClassRepository;
        this.trainRepository = trainRepository;
        this.seatService = seatService;
        this.connectionProvider = connectionProvider;
    }

    // Add a class configuration and generate its physical seats transactionally.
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

        try (Connection connection = connectionProvider.getConnection()) {
            connection.setAutoCommit(false);

            try {
                int trainClassId = trainClassRepository.addTrainClass(
                        connection,
                        trainClass);

                seatService.generateSeats(
                        connection,
                        trainClassId,
                        totalSeats);

                connection.commit();
                return true;

            } catch (SQLException | RuntimeException e) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackException) {
                    e.addSuppressed(rollbackException);
                }
                throw e;
            }
        }
    }

    // Retrieve all train class configurations.
    public List<TrainClass> getAllTrainClasses() throws SQLException {
        return trainClassRepository.getAllTrainClasses();
    }

    // Retrieve class configurations for a particular train.
    public List<TrainClass> getTrainClassesByTrainId(int trainId)
            throws SQLException {

        if (!ValidationUtil.isValidId(trainId)) {
            throw new IllegalArgumentException("Invalid train ID.");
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
            throw new IllegalArgumentException("Invalid train class ID.");
        }

        return trainClassRepository.getTrainClassById(trainClassId);
    }

    // Update a train class and synchronize its physical seats transactionally.
    public boolean updateTrainClass(
            int trainClassId,
            int trainId,
            String classType,
            int totalSeats,
            long farePerKmPaise) throws SQLException {

        if (!ValidationUtil.isValidId(trainClassId)) {
            throw new IllegalArgumentException("Invalid train class ID.");
        }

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

        if (trainClassRepository.existsByTrainIdAndClassTypeExcludingId(
                trainId, normalizedClassType, trainClassId)) {
            throw new IllegalArgumentException(
                    "Another class configuration already uses this class type for the selected train.");
        }

        TrainClass updatedClass = new TrainClass(
                trainClassId,
                trainId,
                normalizedClassType,
                totalSeats,
                farePerKmPaise);

        try (Connection connection = connectionProvider.getConnection()) {
            connection.setAutoCommit(false);

            try {
                TrainClass existingClass = trainClassRepository.getTrainClassById(
                        connection,
                        trainClassId);

                if (existingClass == null) {
                    throw new IllegalArgumentException(
                            "Train class configuration does not exist.");
                }

                seatService.synchronizeSeatCapacity(
                        connection,
                        trainClassId,
                        totalSeats);

                boolean updated = trainClassRepository.updateTrainClass(
                        connection,
                        updatedClass);

                if (!updated) {
                    throw new SQLException(
                            "Train class configuration could not be updated.");
                }

                connection.commit();
                return true;

            } catch (SQLException | RuntimeException e) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackException) {
                    e.addSuppressed(rollbackException);
                }
                throw e;
            }
        }
    }

    // Delete a train class configuration.
    public boolean deleteTrainClass(int trainClassId) throws SQLException {

        if (!ValidationUtil.isValidId(trainClassId)) {
            throw new IllegalArgumentException("Invalid train class ID.");
        }

        TrainClass trainClass = trainClassRepository.getTrainClassById(trainClassId);

        if (trainClass == null) {
            throw new IllegalArgumentException(
                    "Train class configuration does not exist.");
        }

        return trainClassRepository.deleteTrainClass(trainClassId);
    }

    // Validate train class details.
    String validateClassDetails(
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
