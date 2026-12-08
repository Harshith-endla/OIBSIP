
package com.reservation.model;

import java.math.BigDecimal;

public class Reservation {

    // Core reservation details.
    private int reservationId;
    private String pnr;
    private int userId;
    private int scheduleId;
    private int trainClassId;
    private int boardingStationId;
    private int destinationStationId;

    private String bookingDate;
    private int passengerCount;
    private int distanceKm;
    private long totalFarePaise;
    private String status;

    // Additional information populated through database joins.
    private String passengerName;
    private String trainNumber;
    private String trainName;
    private String classType;
    private String source;
    private String destination;
    private String journeyDate;
    private String departureTime;
    private String arrivalTime;

    // Constructor for creating a new reservation.
    public Reservation(
            String pnr,
            int userId,
            int scheduleId,
            int trainClassId,
            int boardingStationId,
            int destinationStationId,
            String bookingDate,
            int passengerCount,
            int distanceKm,
            long totalFarePaise,
            String status) {

        this(
                0,
                pnr,
                userId,
                scheduleId,
                trainClassId,
                boardingStationId,
                destinationStationId,
                bookingDate,
                passengerCount,
                distanceKm,
                totalFarePaise,
                status,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null);
    }

    // Constructor for retrieving a reservation with display information.
    public Reservation(
            int reservationId,
            String pnr,
            int userId,
            int scheduleId,
            int trainClassId,
            int boardingStationId,
            int destinationStationId,
            String bookingDate,
            int passengerCount,
            int distanceKm,
            long totalFarePaise,
            String status,
            String passengerName,
            String trainNumber,
            String trainName,
            String classType,
            String source,
            String destination,
            String journeyDate,
            String departureTime,
            String arrivalTime) {

        this.reservationId = reservationId;
        this.pnr = pnr;
        this.userId = userId;
        this.scheduleId = scheduleId;
        this.trainClassId = trainClassId;
        this.boardingStationId = boardingStationId;
        this.destinationStationId = destinationStationId;
        this.bookingDate = bookingDate;
        this.passengerCount = passengerCount;
        this.distanceKm = distanceKm;
        this.totalFarePaise = totalFarePaise;
        this.status = status;
        this.passengerName = passengerName;
        this.trainNumber = trainNumber;
        this.trainName = trainName;
        this.classType = classType;
        this.source = source;
        this.destination = destination;
        this.journeyDate = journeyDate;
        this.departureTime = departureTime;
        this.arrivalTime = arrivalTime;
    }

    public int getReservationId() {
        return reservationId;
    }

    public String getPnr() {
        return pnr;
    }

    public int getUserId() {
        return userId;
    }

    public int getScheduleId() {
        return scheduleId;
    }

    public int getTrainClassId() {
        return trainClassId;
    }

    public int getBoardingStationId() {
        return boardingStationId;
    }

    public int getDestinationStationId() {
        return destinationStationId;
    }

    public String getBookingDate() {
        return bookingDate;
    }

    public int getPassengerCount() {
        return passengerCount;
    }

    public int getDistanceKm() {
        return distanceKm;
    }

    public long getTotalFarePaise() {
        return totalFarePaise;
    }

    public BigDecimal getTotalFare() {
        return BigDecimal.valueOf(totalFarePaise, 2);
    }

    public String getStatus() {
        return status;
    }

    public String getPassengerName() {
        return passengerName;
    }

    public String getTrainNumber() {
        return trainNumber;
    }

    public String getTrainName() {
        return trainName;
    }

    public String getClassType() {
        return classType;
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
}
