
package com.reservation.service;

import com.reservation.model.Train;
import com.reservation.repository.TrainRepository;
import com.reservation.util.ValidationUtil;

import java.sql.SQLException;
import java.util.List;

public class TrainService {

    private final TrainRepository trainRepository;

    public TrainService() {
        this(new TrainRepository());
    }

    public TrainService(TrainRepository trainRepository) {

        if (trainRepository == null) {
            throw new IllegalArgumentException(
                    "Train repository cannot be null.");
        }

        this.trainRepository = trainRepository;
    }

    // Add a new train after validation.
    public boolean addTrain(
            String trainNumber,
            String trainName,
            String source,
            String destination) throws SQLException {

        validateTrainDetails(
                trainNumber, trainName, source, destination);

        String normalizedTrainNumber = trainNumber.trim();

        if (trainRepository.existsByTrainNumber(normalizedTrainNumber)) {
            throw new IllegalArgumentException(
                    "A train with this train number already exists.");
        }

        Train train = new Train(
                normalizedTrainNumber,
                trainName.trim(),
                source.trim(),
                destination.trim());

        return trainRepository.addTrain(train);
    }

    // Check whether a train number is already used.
    public boolean isTrainNumberAlreadyUsed(
            String trainNumber) throws SQLException {

        if (ValidationUtil.isBlank(trainNumber)) {
            throw new IllegalArgumentException(
                    "Train number is required.");
        }

        return trainRepository.existsByTrainNumber(
                trainNumber.trim());
    }

    // Check whether another train uses the supplied train number.
    public boolean isTrainNumberUsedByAnotherTrain(
            String trainNumber,
            int trainId) throws SQLException {

        if (ValidationUtil.isBlank(trainNumber)) {
            throw new IllegalArgumentException(
                    "Train number is required.");
        }

        if (trainId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid train ID.");
        }

        return trainRepository.existsByTrainNumberExcludingTrainId(
                trainNumber.trim(), trainId);
    }

    // Retrieve all trains.
    public List<Train> getAllTrains() throws SQLException {
        return trainRepository.getAllTrains();
    }

    // Retrieve a train by ID.
    public Train getTrainById(int trainId) throws SQLException {

        if (trainId <= 0) {
            throw new IllegalArgumentException("Invalid train ID.");
        }

        return trainRepository.getTrainById(trainId);
    }

    // Update an existing train.
    public boolean updateTrain(
            int trainId,
            String trainNumber,
            String trainName,
            String source,
            String destination) throws SQLException {

        if (trainId <= 0) {
            throw new IllegalArgumentException("Invalid train ID.");
        }

        validateTrainDetails(
                trainNumber, trainName, source, destination);

        String normalizedTrainNumber = trainNumber.trim();

        if (trainRepository.existsByTrainNumberExcludingTrainId(
                normalizedTrainNumber, trainId)) {

            throw new IllegalArgumentException(
                    "Another train with this train number already exists.");
        }

        Train train = new Train(
                trainId,
                normalizedTrainNumber,
                trainName.trim(),
                source.trim(),
                destination.trim());

        return trainRepository.updateTrain(train);
    }

    // Delete a train only if it has no associated schedules.
    public boolean deleteTrain(int trainId) throws SQLException {

        if (trainId <= 0) {
            throw new IllegalArgumentException("Invalid train ID.");
        }

        if (trainRepository.hasSchedulesForTrain(trainId)) {
            throw new IllegalStateException(
                    "Cannot delete this train because it has existing schedules. "
                            + "Delete its schedules first.");
        }

        return trainRepository.deleteTrain(trainId);
    }

    // Validate train information.
    private void validateTrainDetails(
            String trainNumber,
            String trainName,
            String source,
            String destination) {

        if (ValidationUtil.isBlank(trainNumber)
                || ValidationUtil.isBlank(trainName)
                || ValidationUtil.isBlank(source)
                || ValidationUtil.isBlank(destination)) {

            throw new IllegalArgumentException(
                    "All train details are required.");
        }

        if (source.trim().equalsIgnoreCase(destination.trim())) {

            throw new IllegalArgumentException(
                    "Source and destination cannot be the same.");
        }
    }
}
