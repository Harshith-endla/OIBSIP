
package com.reservation.service;

import com.reservation.model.TrainRouteStation;
import com.reservation.repository.TrainRouteStationRepository;
import com.reservation.util.ValidationUtil;

import java.sql.SQLException;
import java.util.List;

public class TrainRouteStationService {

    private final TrainRouteStationRepository routeStationRepository;

    public TrainRouteStationService() {
        this(new TrainRouteStationRepository());
    }

    public TrainRouteStationService(
            TrainRouteStationRepository routeStationRepository) {

        if (routeStationRepository == null) {
            throw new IllegalArgumentException(
                    "Train route station repository cannot be null.");
        }

        this.routeStationRepository = routeStationRepository;
    }

    // Add a station to a train's fixed route.
    public boolean addRouteStation(
            int trainId,
            int stationId,
            int stopSequence,
            long distanceFromStartKm) throws SQLException {

        if (!ValidationUtil.isValidId(trainId)) {
            throw new IllegalArgumentException("Invalid train ID.");
        }

        if (!ValidationUtil.isValidId(stationId)) {
            throw new IllegalArgumentException("Invalid station ID.");
        }

        if (stopSequence <= 0) {
            throw new IllegalArgumentException(
                    "Stop sequence must be greater than zero.");
        }

        if (distanceFromStartKm < 0) {
            throw new IllegalArgumentException(
                    "Distance cannot be negative.");
        }

        List<TrainRouteStation> route = routeStationRepository.getRouteByTrainId(trainId);

        if (routeStationRepository.existsByTrainIdAndStationId(
                trainId, stationId)) {

            throw new IllegalArgumentException(
                    "This station already exists in the train route.");
        }

        if (route.isEmpty()) {

            if (stopSequence != 1 || distanceFromStartKm != 0) {
                throw new IllegalArgumentException(
                        "The first route station must have sequence 1 "
                                + "and distance 0 km.");
            }

        } else {

            TrainRouteStation lastStation = route.get(route.size() - 1);

            if (stopSequence != lastStation.getStopSequence() + 1) {
                throw new IllegalArgumentException(
                        "Stop sequence must follow the previous station.");
            }

            if (distanceFromStartKm <= lastStation.getDistanceFromStartKm()) {

                throw new IllegalArgumentException(
                        "Distance must be greater than the previous station.");
            }
        }

        TrainRouteStation routeStation = new TrainRouteStation(
                trainId,
                stationId,
                stopSequence,
                distanceFromStartKm);

        return routeStationRepository.addRouteStation(routeStation);
    }

    // Retrieve a train's complete route.
    public List<TrainRouteStation> getRouteByTrainId(int trainId)
            throws SQLException {

        if (!ValidationUtil.isValidId(trainId)) {
            throw new IllegalArgumentException("Invalid train ID.");
        }

        return routeStationRepository.getRouteByTrainId(trainId);
    }

    // Remove a station from a train's route.
    public boolean deleteRouteStation(int trainRouteStationId)
            throws SQLException {

        if (!ValidationUtil.isValidId(trainRouteStationId)) {
            throw new IllegalArgumentException(
                    "Invalid train route station ID.");
        }

        return routeStationRepository.deleteRouteStation(
                trainRouteStationId);
    }
}
