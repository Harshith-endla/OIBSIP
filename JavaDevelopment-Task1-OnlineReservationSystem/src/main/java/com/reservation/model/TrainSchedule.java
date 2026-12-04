
package com.reservation.model;

public class TrainSchedule {

    private int scheduleId;
    private int trainId;
    private String trainNumber;
    private String trainName;
    private String source;
    private String destination;
    private String journeyDate;
    private String departureTime;
    private String arrivalTime;

    // Constructor with station details.
    public TrainSchedule(
            int scheduleId,
            int trainId,
            String trainNumber,
            String trainName,
            String source,
            String destination,
            String journeyDate,
            String departureTime,
            String arrivalTime) {

        this.scheduleId = scheduleId;
        this.trainId = trainId;
        this.trainNumber = trainNumber;
        this.trainName = trainName;
        this.source = source;
        this.destination = destination;
        this.journeyDate = journeyDate;
        this.departureTime = departureTime;
        this.arrivalTime = arrivalTime;
    }

    // Backward-compatible constructor.
    public TrainSchedule(
            int scheduleId,
            int trainId,
            String trainNumber,
            String trainName,
            String journeyDate,
            String departureTime,
            String arrivalTime) {

        this(
                scheduleId,
                trainId,
                trainNumber,
                trainName,
                null,
                null,
                journeyDate,
                departureTime,
                arrivalTime);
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

    public String getSource() {
        return source;
    }

    public String getDestination() {
        return destination;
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

    @Override
    public String toString() {
        return trainNumber + " - " + trainName
                + " | " + source + " to " + destination
                + " | " + journeyDate
                + " | " + departureTime + " - " + arrivalTime;
    }
}
