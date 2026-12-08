
package com.reservation.model;

public class TrainSchedule {

    private int scheduleId;
    private int trainId;
    private String trainNumber;
    private String trainName;
    private String serviceDate;
    private String direction;
    private String departureDateTime;
    private Integer returnOfScheduleId;

    public TrainSchedule(
            int scheduleId,
            int trainId,
            String trainNumber,
            String trainName,
            String serviceDate,
            String direction,
            String departureDateTime,
            Integer returnOfScheduleId) {

        this.scheduleId = scheduleId;
        this.trainId = trainId;
        this.trainNumber = trainNumber;
        this.trainName = trainName;
        this.serviceDate = serviceDate;
        this.direction = direction;
        this.departureDateTime = departureDateTime;
        this.returnOfScheduleId = returnOfScheduleId;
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

    public String getServiceDate() {
        return serviceDate;
    }

    public String getDirection() {
        return direction;
    }

    public String getDepartureDateTime() {
        return departureDateTime;
    }

    public Integer getReturnOfScheduleId() {
        return returnOfScheduleId;
    }

    @Override
    public String toString() {

        return trainNumber + " - " + trainName
                + " | " + direction
                + " | " + serviceDate
                + " | " + departureDateTime;
    }
}
