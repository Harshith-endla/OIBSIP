
package com.reservation.model;

public class TrainClass {

    private int trainClassId;
    private int trainId;
    private String classType;
    private int totalSeats;
    private long farePerKmPaise;

    public TrainClass(
            int trainClassId,
            int trainId,
            String classType,
            int totalSeats,
            long farePerKmPaise) {

        this.trainClassId = trainClassId;
        this.trainId = trainId;
        this.classType = classType;
        this.totalSeats = totalSeats;
        this.farePerKmPaise = farePerKmPaise;
    }

    public TrainClass(
            int trainId,
            String classType,
            int totalSeats,
            long farePerKmPaise) {

        this(0, trainId, classType, totalSeats, farePerKmPaise);
    }

    public int getTrainClassId() {
        return trainClassId;
    }

    public int getTrainId() {
        return trainId;
    }

    public String getClassType() {
        return classType;
    }

    public int getTotalSeats() {
        return totalSeats;
    }

    public long getFarePerKmPaise() {
        return farePerKmPaise;
    }

    public void setTrainClassId(int trainClassId) {
        this.trainClassId = trainClassId;
    }

    public void setTrainId(int trainId) {
        this.trainId = trainId;
    }

    public void setClassType(String classType) {
        this.classType = classType;
    }

    public void setTotalSeats(int totalSeats) {
        this.totalSeats = totalSeats;
    }

    public void setFarePerKmPaise(long farePerKmPaise) {
        this.farePerKmPaise = farePerKmPaise;
    }

    @Override
    public String toString() {
        return classType;
    }
}
