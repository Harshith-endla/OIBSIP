
package com.reservation.service;

import com.reservation.model.Station;
import com.reservation.repository.StationRepository;
import com.reservation.util.ValidationUtil;

import java.sql.SQLException;
import java.util.List;

public class StationService {

    private final StationRepository stationRepository;

    public StationService() {
        this(new StationRepository());
    }

    public StationService(StationRepository stationRepository) {

        if (stationRepository == null) {
            throw new IllegalArgumentException(
                    "Station repository cannot be null.");
        }

        this.stationRepository = stationRepository;
    }

    // Add a new station.
    public boolean addStation(
            String stationCode,
            String stationName) throws SQLException {

        validateStationDetails(stationCode, stationName);

        String normalizedCode = stationCode.trim().toUpperCase();
        String normalizedName = stationName.trim();

        if (stationRepository.existsByStationCode(normalizedCode)) {
            throw new IllegalArgumentException(
                    "A station with this station code already exists.");
        }

        Station station = new Station(
                normalizedCode,
                normalizedName);

        return stationRepository.addStation(station);
    }

    // Retrieve all stations.
    public List<Station> getAllStations() throws SQLException {
        return stationRepository.getAllStations();
    }

    // Retrieve a station by ID.
    public Station getStationById(int stationId) throws SQLException {

        if (!ValidationUtil.isValidId(stationId)) {
            throw new IllegalArgumentException("Invalid station ID.");
        }

        return stationRepository.getStationById(stationId);
    }

    // Update an existing station.
    public boolean updateStation(
            int stationId,
            String stationCode,
            String stationName) throws SQLException {

        if (!ValidationUtil.isValidId(stationId)) {
            throw new IllegalArgumentException("Invalid station ID.");
        }

        validateStationDetails(stationCode, stationName);

        String normalizedCode = stationCode.trim().toUpperCase();
        String normalizedName = stationName.trim();

        List<Station> stations = stationRepository.getAllStations();

        for (Station existingStation : stations) {

            if (existingStation.getStationCode().equalsIgnoreCase(
                    normalizedCode)
                    && existingStation.getStationId() != stationId) {

                throw new IllegalArgumentException(
                        "Another station with this station code already exists.");
            }
        }

        return stationRepository.updateStation(
                stationId,
                normalizedCode,
                normalizedName);
    }

    // Delete a station.
    public boolean deleteStation(int stationId) throws SQLException {

        if (!ValidationUtil.isValidId(stationId)) {
            throw new IllegalArgumentException("Invalid station ID.");
        }

        return stationRepository.deleteStation(stationId);
    }

    // Validate station details.
    private void validateStationDetails(
            String stationCode,
            String stationName) {

        if (ValidationUtil.isBlank(stationCode)
                || ValidationUtil.isBlank(stationName)) {

            throw new IllegalArgumentException(
                    "Station code and station name are required.");
        }
    }
}
