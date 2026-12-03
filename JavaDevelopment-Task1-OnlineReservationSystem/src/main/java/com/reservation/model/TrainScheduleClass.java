
package com.reservation.model;

public class TrainScheduleClass {

    private int scheduleClassId;
    private int scheduleId;
    private String classType;
    private int totalSeats;
    private int availableSeats;
    private double farePerSeat;

    public TrainScheduleClass(
            int scheduleClassId,
            int scheduleId,
            String classType,
            int totalSeats,
            int availableSeats,
            double farePerSeat) {

        this.scheduleClassId = scheduleClassId;
        this.scheduleId = scheduleId;
        this.classType = classType;
        this.totalSeats = totalSeats;
        this.availableSeats = availableSeats;
        this.farePerSeat = farePerSeat;
    }

    public int getScheduleClassId() {
        return scheduleClassId;
    }

    public int getScheduleId() {
        return scheduleId;
    }

    public String getClassType() {
        return classType;
    }

    public int getTotalSeats() {
        return totalSeats;
    }

    public int getAvailableSeats() {
        return availableSeats;
    }

    public double getFarePerSeat() {
        return farePerSeat;
    }

    public void setScheduleClassId(int scheduleClassId) {
        this.scheduleClassId = scheduleClassId;
    }

    public void setScheduleId(int scheduleId) {
        this.scheduleId = scheduleId;
    }

    public void setClassType(String classType) {
        this.classType = classType;
    }

    public void setTotalSeats(int totalSeats) {
        this.totalSeats = totalSeats;
    }

    public void setAvailableSeats(int availableSeats) {
        this.availableSeats = availableSeats;
    }

    public void setFarePerSeat(double farePerSeat) {
        this.farePerSeat = farePerSeat;
    }
}
