
package com.reservation.model;

import java.time.LocalDateTime;

public class ScheduleStop {

    private int scheduleStopId;
    private int scheduleId;
    private int stationId;
    private String stationCode;
    private String stationName;
    private int stopSequence;
    private LocalDateTime arrivalDatetime;
    private LocalDateTime departureDatetime;

    // Constructor for retrieving an existing schedule stop.
    public ScheduleStop(
            int scheduleStopId,
            int scheduleId,
            int stationId,
            String stationCode,
            String stationName,
            int stopSequence,
            LocalDateTime arrivalDatetime,
            LocalDateTime departureDatetime) {

        this.scheduleStopId = scheduleStopId;
        this.scheduleId = scheduleId;
        this.stationId = stationId;
        this.stationCode = stationCode;
        this.stationName = stationName;
        this.stopSequence = stopSequence;
        this.arrivalDatetime = arrivalDatetime;
        this.departureDatetime = departureDatetime;
    }

    // Constructor for adding a stop to a schedule.
    public ScheduleStop(
            int scheduleId,
            int stationId,
            int stopSequence,
            LocalDateTime arrivalDatetime,
            LocalDateTime departureDatetime) {

        this(0, scheduleId, stationId, null, null,
                stopSequence, arrivalDatetime, departureDatetime);
    }

    public int getScheduleStopId() {
        return scheduleStopId;
    }

    public int getScheduleId() {
        return scheduleId;
    }

    public int getStationId() {
        return stationId;
    }

    public String getStationCode() {
        return stationCode;
    }

    public String getStationName() {
        return stationName;
    }

    public int getStopSequence() {
        return stopSequence;
    }

    public LocalDateTime getArrivalDatetime() {
        return arrivalDatetime;
    }

    public LocalDateTime getDepartureDatetime() {
        return departureDatetime;
    }

    public void setScheduleStopId(int scheduleStopId) {
        this.scheduleStopId = scheduleStopId;
    }

    @Override
    public String toString() {
        return stopSequence + ". " + stationCode + " - " + stationName;
    }
}
