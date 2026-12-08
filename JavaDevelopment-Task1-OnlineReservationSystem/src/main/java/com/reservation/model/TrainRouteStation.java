
package com.reservation.model;

public class TrainRouteStation {

    private int trainRouteStationId;
    private int trainId;
    private int stationId;
    private String stationCode;
    private String stationName;
    private int stopSequence;
    private long distanceFromStartKm;

    // Constructor for retrieving an existing route station.
    public TrainRouteStation(
            int trainRouteStationId,
            int trainId,
            int stationId,
            String stationCode,
            String stationName,
            int stopSequence,
            long distanceFromStartKm) {

        this.trainRouteStationId = trainRouteStationId;
        this.trainId = trainId;
        this.stationId = stationId;
        this.stationCode = stationCode;
        this.stationName = stationName;
        this.stopSequence = stopSequence;
        this.distanceFromStartKm = distanceFromStartKm;
    }

    // Constructor for adding a station to a train's route.
    public TrainRouteStation(
            int trainId,
            int stationId,
            int stopSequence,
            long distanceFromStartKm) {

        this(0, trainId, stationId, null, null,
                stopSequence, distanceFromStartKm);
    }

    public int getTrainRouteStationId() {
        return trainRouteStationId;
    }

    public int getTrainId() {
        return trainId;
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

    public long getDistanceFromStartKm() {
        return distanceFromStartKm;
    }

    public void setTrainRouteStationId(int trainRouteStationId) {
        this.trainRouteStationId = trainRouteStationId;
    }

    @Override
    public String toString() {
        return stopSequence + ". " + stationCode + " - " + stationName
                + " (" + distanceFromStartKm + " km)";
    }
}
