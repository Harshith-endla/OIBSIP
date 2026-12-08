
package com.reservation.model;

public class ReservationPassenger {

    private int passengerId;
    private int reservationId;
    private int scheduleId;
    private int trainClassId;

    private String passengerName;
    private String dateOfBirth;
    private String gender;
    private String seatNumber;

    // Constructor for creating and retrieving passenger details.
    public ReservationPassenger(
            int passengerId,
            int reservationId,
            int scheduleId,
            int trainClassId,
            String passengerName,
            String dateOfBirth,
            String gender,
            String seatNumber) {

        this.passengerId = passengerId;
        this.reservationId = reservationId;
        this.scheduleId = scheduleId;
        this.trainClassId = trainClassId;
        this.passengerName = passengerName;
        this.dateOfBirth = dateOfBirth;
        this.gender = gender;
        this.seatNumber = seatNumber;
    }

    public int getPassengerId() {
        return passengerId;
    }

    public int getReservationId() {
        return reservationId;
    }

    public int getScheduleId() {
        return scheduleId;
    }

    public int getTrainClassId() {
        return trainClassId;
    }

    // Temporary compatibility method for existing UI code.
    public int getScheduleClassId() {
        return trainClassId;
    }

    public String getPassengerName() {
        return passengerName;
    }

    public String getDateOfBirth() {
        return dateOfBirth;
    }

    public String getGender() {
        return gender;
    }

    public String getSeatNumber() {
        return seatNumber;
    }
}
