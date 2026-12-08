
package com.reservation.model;

public class Train {

    private int trainId;
    private String trainNumber;
    private String trainName;

    public Train(
            int trainId,
            String trainNumber,
            String trainName) {

        this.trainId = trainId;
        this.trainNumber = trainNumber;
        this.trainName = trainName;
    }

    public Train(
            String trainNumber,
            String trainName) {

        this(0, trainNumber, trainName);
    }

    public int getTrainId() {
        return trainId;
    }

    public String getTrainNumber() {
        return trainNumber;
    }

    public String getTrainName() {
        return trainName;
    }

    public void setTrainId(int trainId) {
        this.trainId = trainId;
    }

    @Override
    public String toString() {
        return trainNumber + " - " + trainName;
    }
}
