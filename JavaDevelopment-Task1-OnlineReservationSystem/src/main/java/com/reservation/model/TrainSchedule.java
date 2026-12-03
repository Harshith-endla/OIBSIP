
package com.reservation.model;

public class TrainSchedule {

    private int scheduleId;
    private int trainId;
    private String trainNumber;
    private String trainName;
    private String journeyDate;
    private String departureTime;
    private String arrivalTime;

    public TrainSchedule(
            int scheduleId,
            int trainId,
            String trainNumber,
            String trainName,
            String journeyDate,
            String departureTime,
            String arrivalTime) {

        this.scheduleId = scheduleId;
        this.trainId = trainId;
        this.trainNumber = trainNumber;
        this.trainName = trainName;
        this.journeyDate = journeyDate;
        this.departureTime = departureTime;
        this.arrivalTime = arrivalTime;
    }

    public int getScheduleId() {
        return scheduleId;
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

    public String getJourneyDate() {
        return journeyDate;
    }

    public String getDepartureTime() {
        return departureTime;
    }

    public String getArrivalTime() {
        return arrivalTime;
    }

    // Display readable schedule details in dropdowns.
    @Override
    public String toString() {
        return trainNumber + " - " + trainName
                + " | " + journeyDate
                + " | " + departureTime + " - " + arrivalTime;
    }
}
