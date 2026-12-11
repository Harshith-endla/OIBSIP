
package com.reservation.service;

import com.reservation.database.DatabaseConnection;
import com.reservation.model.Train;
import com.reservation.model.TrainClass;
import com.reservation.model.TrainClassSeat;
import com.reservation.repository.TrainClassRepository;
import com.reservation.repository.TrainClassSeatRepository;
import com.reservation.repository.TrainRepository;
import com.reservation.util.ValidationUtil;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class TrainService {

    private final TrainRepository trainRepository;
    private final TrainClassRepository trainClassRepository;
    private final TrainClassSeatRepository seatRepository;
    private final TrainClassService trainClassService;

    public TrainService() {
        this(
                new TrainRepository(),
                new TrainClassRepository(),
                new TrainClassSeatRepository(),
                new TrainClassService());
    }

    public TrainService(TrainRepository trainRepository) {
        this(
                trainRepository,
                new TrainClassRepository(),
                new TrainClassSeatRepository(),
                new TrainClassService());
    }

    public TrainService(
            TrainRepository trainRepository,
            TrainClassRepository trainClassRepository,
            TrainClassSeatRepository seatRepository,
            TrainClassService trainClassService) {

        if (trainRepository == null) {
            throw new IllegalArgumentException(
                    "Train repository cannot be null.");
        }

        if (trainClassRepository == null) {
            throw new IllegalArgumentException(
                    "Train class repository cannot be null.");
        }

        if (seatRepository == null) {
            throw new IllegalArgumentException(
                    "Train class seat repository cannot be null.");
        }

        if (trainClassService == null) {
            throw new IllegalArgumentException(
                    "Train class service cannot be null.");
        }

        this.trainRepository = trainRepository;
        this.trainClassRepository = trainClassRepository;
        this.seatRepository = seatRepository;
        this.trainClassService = trainClassService;
    }

    public boolean addTrain(
            String trainNumber,
            String trainName) throws SQLException {

        validateTrainDetails(trainNumber, trainName);

        String normalizedTrainNumber = trainNumber.trim();

        if (trainRepository.existsByTrainNumber(normalizedTrainNumber)) {
            throw new IllegalArgumentException(
                    "A train with this train number already exists.");
        }

        Train train = new Train(
                normalizedTrainNumber,
                trainName.trim());

        return trainRepository.addTrain(train);
    }

    // Add a train, its class configurations and all physical seats
    // within a single database transaction.
    public boolean addTrainWithClasses(
            String trainNumber,
            String trainName,
            List<TrainClass> trainClasses) throws SQLException {

        validateTrainDetails(trainNumber, trainName);

        if (trainClasses == null || trainClasses.isEmpty()) {
            throw new IllegalArgumentException(
                    "At least one train class is required.");
        }

        String normalizedTrainNumber = trainNumber.trim();

        if (trainRepository.existsByTrainNumber(normalizedTrainNumber)) {
            throw new IllegalArgumentException(
                    "A train with this train number already exists.");
        }

        Train train = new Train(
                normalizedTrainNumber,
                trainName.trim());

        try (Connection connection = DatabaseConnection.getConnection()) {
            return addTrainWithClasses(connection, train, trainClasses);
        }
    }

    // Connection-aware overload for transaction testing and reuse.
    public boolean addTrainWithClasses(
            Connection connection,
            Train train,
            List<TrainClass> trainClasses) throws SQLException {

        if (connection == null) {
            throw new IllegalArgumentException(
                    "Database connection cannot be null.");
        }

        if (train == null) {
            throw new IllegalArgumentException(
                    "Train details cannot be empty.");
        }

        validateTrainDetails(
                train.getTrainNumber(),
                train.getTrainName());

        if (trainClasses == null || trainClasses.isEmpty()) {
            throw new IllegalArgumentException(
                    "At least one train class is required.");
        }

        if (connection.getAutoCommit()) {
            connection.setAutoCommit(false);
        }

        try {
            // Insert the train and retrieve its generated ID.
            int trainId = trainRepository.addTrain(connection, train);

            if (!ValidationUtil.isValidId(trainId)) {
                throw new SQLException(
                        "Unable to retrieve the generated train ID.");
            }

            Set<String> submittedClassTypes = new HashSet<>();

            // Insert each class and generate its physical seats.
            for (TrainClass trainClass : trainClasses) {

                if (trainClass == null) {
                    throw new IllegalArgumentException(
                            "Train class details cannot be empty.");
                }

                String normalizedClassType = trainClassService.validateClassDetails(
                        trainId,
                        trainClass.getClassType(),
                        trainClass.getTotalSeats(),
                        trainClass.getFarePerKmPaise());

                if (!submittedClassTypes.add(normalizedClassType)) {
                    throw new IllegalArgumentException(
                            "Duplicate class type: "
                                    + normalizedClassType);
                }

                trainClass.setTrainId(trainId);
                trainClass.setClassType(normalizedClassType);

                // Insert the class and retrieve its generated ID.
                int trainClassId = trainClassRepository.addTrainClass(
                        connection, trainClass);

                if (!ValidationUtil.isValidId(trainClassId)) {
                    throw new SQLException(
                            "Unable to retrieve the generated train class ID.");
                }

                // Generate physical seats using the same transaction.
                for (int seatNumber = 1; seatNumber <= trainClass.getTotalSeats(); seatNumber++) {

                    String seatLabel = String.valueOf(seatNumber);

                    TrainClassSeat seat = new TrainClassSeat(
                            trainClassId,
                            seatLabel);

                    if (!seatRepository.addSeat(connection, seat)) {
                        throw new SQLException(
                                "Unable to generate seat "
                                        + seatLabel
                                        + " for class "
                                        + normalizedClassType + ".");
                    }
                }
            }

            // Commit only after the train, classes and seats succeed.
            connection.commit();

            return true;

        } catch (SQLException | RuntimeException exception) {

            try {
                connection.rollback();
            } catch (SQLException rollbackException) {
                exception.addSuppressed(rollbackException);
            }

            throw exception;
        }
    }

    public boolean isTrainNumberAlreadyUsed(String trainNumber)
            throws SQLException {

        if (ValidationUtil.isBlank(trainNumber)) {
            throw new IllegalArgumentException("Train number is required.");
        }

        return trainRepository.existsByTrainNumber(trainNumber.trim());
    }

    public boolean isTrainNumberUsedByAnotherTrain(
            String trainNumber,
            int trainId) throws SQLException {

        if (ValidationUtil.isBlank(trainNumber)) {
            throw new IllegalArgumentException("Train number is required.");
        }

        if (!ValidationUtil.isValidId(trainId)) {
            throw new IllegalArgumentException("Invalid train ID.");
        }

        return trainRepository.existsByTrainNumberExcludingTrainId(
                trainNumber.trim(), trainId);
    }

    public List<Train> getAllTrains() throws SQLException {
        return trainRepository.getAllTrains();
    }

    public Train getTrainById(int trainId) throws SQLException {

        if (!ValidationUtil.isValidId(trainId)) {
            throw new IllegalArgumentException("Invalid train ID.");
        }

        return trainRepository.getTrainById(trainId);
    }

    public boolean updateTrain(
            int trainId,
            String trainNumber,
            String trainName) throws SQLException {

        if (!ValidationUtil.isValidId(trainId)) {
            throw new IllegalArgumentException("Invalid train ID.");
        }

        validateTrainDetails(trainNumber, trainName);

        String normalizedTrainNumber = trainNumber.trim();

        if (trainRepository.existsByTrainNumberExcludingTrainId(
                normalizedTrainNumber, trainId)) {
            throw new IllegalArgumentException(
                    "Another train with this train number already exists.");
        }

        Train train = new Train(
                trainId,
                normalizedTrainNumber,
                trainName.trim());

        return trainRepository.updateTrain(train);
    }

    public boolean deleteTrain(int trainId) throws SQLException {

        if (!ValidationUtil.isValidId(trainId)) {
            throw new IllegalArgumentException("Invalid train ID.");
        }

        if (trainRepository.hasSchedulesForTrain(trainId)) {
            throw new IllegalStateException(
                    "Cannot delete this train because it has existing schedules. "
                            + "Delete its schedules first.");
        }

        return trainRepository.deleteTrain(trainId);
    }

    private void validateTrainDetails(
            String trainNumber,
            String trainName) {

        if (ValidationUtil.isBlank(trainNumber)
                || ValidationUtil.isBlank(trainName)) {
            throw new IllegalArgumentException(
                    "Train number and train name are required.");
        }
    }
}
