
package com.reservation.service;

import com.reservation.model.TrainClass;
import com.reservation.model.TrainClassSeat;
import com.reservation.repository.TrainClassRepository;
import com.reservation.repository.TrainClassSeatRepository;
import com.reservation.util.ValidationUtil;

import java.sql.SQLException;
import java.util.List;

public class TrainClassSeatService {

    private final TrainClassSeatRepository seatRepository;
    private final TrainClassRepository trainClassRepository;

    public TrainClassSeatService() {
        this(
                new TrainClassSeatRepository(),
                new TrainClassRepository());
    }

    public TrainClassSeatService(
            TrainClassSeatRepository seatRepository,
            TrainClassRepository trainClassRepository) {

        if (seatRepository == null) {
            throw new IllegalArgumentException(
                    "Train class seat repository cannot be null.");
        }

        if (trainClassRepository == null) {
            throw new IllegalArgumentException(
                    "Train class repository cannot be null.");
        }

        this.seatRepository = seatRepository;
        this.trainClassRepository = trainClassRepository;
    }

    // Generate physical seats for a train class.
    public int generateSeats(int trainClassId)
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

        List<TrainClassSeat> existingSeats = seatRepository.getSeatsByTrainClassId(trainClassId);

        if (existingSeats.size() > trainClass.getTotalSeats()) {
            throw new IllegalStateException(
                    "Existing physical seats exceed the configured capacity.");
        }

        int generatedCount = 0;

        for (int seatNumber = 1; seatNumber <= trainClass.getTotalSeats(); seatNumber++) {

            String seatLabel = String.valueOf(seatNumber);

            if (seatRepository.existsByTrainClassIdAndSeatNumber(
                    trainClassId, seatLabel)) {
                continue;
            }

            TrainClassSeat seat = new TrainClassSeat(
                    trainClassId,
                    seatLabel);

            if (!seatRepository.addSeat(seat)) {
                throw new SQLException(
                        "Unable to generate seat " + seatLabel + ".");
            }

            generatedCount++;
        }

        return generatedCount;
    }

    // Retrieve all physical seats for a train class.
    public List<TrainClassSeat> getSeatsByTrainClassId(
            int trainClassId) throws SQLException {

        if (!ValidationUtil.isValidId(trainClassId)) {
            throw new IllegalArgumentException(
                    "Invalid train class ID.");
        }

        TrainClass trainClass = trainClassRepository.getTrainClassById(trainClassId);

        if (trainClass == null) {
            throw new IllegalArgumentException(
                    "Train class configuration does not exist.");
        }

        return seatRepository.getSeatsByTrainClassId(trainClassId);
    }
}
