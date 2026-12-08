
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
