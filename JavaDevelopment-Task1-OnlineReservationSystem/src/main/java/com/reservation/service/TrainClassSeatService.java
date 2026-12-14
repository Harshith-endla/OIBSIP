
package com.reservation.service;

import com.reservation.model.TrainClass;
import com.reservation.model.TrainClassSeat;
import com.reservation.repository.TrainClassRepository;
import com.reservation.repository.TrainClassSeatRepository;
import com.reservation.util.ValidationUtil;

import java.sql.Connection;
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

    // Generate physical seats using an existing transaction connection.
    public int generateSeats(
            Connection connection,
            int trainClassId,
            int totalSeats) throws SQLException {

        if (connection == null) {
            throw new IllegalArgumentException(
                    "Database connection cannot be null.");
        }

        if (!ValidationUtil.isValidId(trainClassId)) {
            throw new IllegalArgumentException(
                    "Invalid train class ID.");
        }

        if (totalSeats <= 0) {
            throw new IllegalArgumentException(
                    "Total seats must be greater than zero.");
        }

        int generatedCount = 0;

        for (int seatNumber = 1; seatNumber <= totalSeats; seatNumber++) {

            String seatLabel = String.valueOf(seatNumber);

            if (seatRepository.existsByTrainClassIdAndSeatNumber(
                    connection, trainClassId, seatLabel)) {
                continue;
            }

            TrainClassSeat seat = new TrainClassSeat(
                    trainClassId,
                    seatLabel);

            seatRepository.addSeat(connection, seat);

            generatedCount++;
        }

        return generatedCount;
    }

    // Synchronize physical seat count with the requested capacity
    // using an existing transaction connection.
    public void synchronizeSeatCapacity(
            Connection connection,
            int trainClassId,
            int newTotalSeats) throws SQLException {

        if (connection == null) {
            throw new IllegalArgumentException(
                    "Database connection cannot be null.");
        }

        if (!ValidationUtil.isValidId(trainClassId)) {
            throw new IllegalArgumentException(
                    "Invalid train class ID.");
        }

        if (newTotalSeats <= 0) {
            throw new IllegalArgumentException(
                    "Total seats must be greater than zero.");
        }

        List<TrainClassSeat> existingSeats = seatRepository.getSeatsByTrainClassId(
                connection, trainClassId);

        int currentTotalSeats = existingSeats.size();

        if (currentTotalSeats == newTotalSeats) {
            return;
        }

        if (currentTotalSeats < newTotalSeats) {

            int additionalSeats = newTotalSeats - currentTotalSeats;

            int generatedSeats = generateSeats(
                    connection,
                    trainClassId,
                    newTotalSeats);

            if (generatedSeats != additionalSeats) {
                throw new SQLException(
                        "Unable to generate the required additional physical seats.");
            }

            return;
        }

        int seatsToRemove = currentTotalSeats - newTotalSeats;

        List<TrainClassSeat> removableSeats = seatRepository.getUnallocatedSeatsByTrainClassId(
                connection, trainClassId);

        if (removableSeats.size() < seatsToRemove) {
            throw new SQLException(
                    "Cannot reduce capacity. There are not enough "
                            + "unallocated physical seats to remove.");
        }

        for (int index = 0; index < seatsToRemove; index++) {

            TrainClassSeat seat = removableSeats.get(index);

            if (!seatRepository.deleteSeat(
                    connection, seat.getTrainClassSeatId())) {

                throw new SQLException(
                        "Unable to remove physical seat "
                                + seat.getSeatNumber() + ".");
            }
        }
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
