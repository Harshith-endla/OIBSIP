
package com.reservation.model;

public class TrainClassSeat {

    private int trainClassSeatId;
    private int trainClassId;
    private String seatNumber;

    // Constructor for retrieving an existing seat.
    public TrainClassSeat(
            int trainClassSeatId,
            int trainClassId,
            String seatNumber) {

        this.trainClassSeatId = trainClassSeatId;
        this.trainClassId = trainClassId;
        this.seatNumber = seatNumber;
    }

    // Constructor for creating a new seat.
    public TrainClassSeat(
            int trainClassId,
            String seatNumber) {

        this(0, trainClassId, seatNumber);
    }

    public int getTrainClassSeatId() {
        return trainClassSeatId;
    }

    public int getTrainClassId() {
        return trainClassId;
    }

    public String getSeatNumber() {
        return seatNumber;
    }

    public void setTrainClassSeatId(int trainClassSeatId) {
        this.trainClassSeatId = trainClassSeatId;
    }

    public void setTrainClassId(int trainClassId) {
        this.trainClassId = trainClassId;
    }

    public void setSeatNumber(String seatNumber) {
        this.seatNumber = seatNumber;
    }

    @Override
    public String toString() {
        return seatNumber;
    }
}
