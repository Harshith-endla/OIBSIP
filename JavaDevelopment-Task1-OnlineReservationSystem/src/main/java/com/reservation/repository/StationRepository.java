
package com.reservation.repository;

import com.reservation.database.DatabaseConnection;
import com.reservation.model.Station;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class StationRepository {

    // Add a new station.
    public boolean addStation(Station station) throws SQLException {

        String sql = """
                INSERT INTO Stations (station_code, station_name)
                VALUES (?, ?)
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, station.getStationCode());
            statement.setString(2, station.getStationName());

            return statement.executeUpdate() == 1;
        }
    }

    // Check whether a station code already exists.
    public boolean existsByStationCode(String stationCode)
            throws SQLException {

        String sql = """
                SELECT 1
                FROM Stations
                WHERE station_code = ?
                LIMIT 1
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, stationCode);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    // Retrieve all stations.
    public List<Station> getAllStations() throws SQLException {

        List<Station> stations = new ArrayList<>();

        String sql = """
                SELECT station_id, station_code, station_name
                FROM Stations
                ORDER BY station_name
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                stations.add(mapStation(resultSet));
            }
        }

        return stations;
    }

    // Find a station using its ID.
    public Station getStationById(int stationId) throws SQLException {

        String sql = """
                SELECT station_id, station_code, station_name
                FROM Stations
                WHERE station_id = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, stationId);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return mapStation(resultSet);
                }
            }
        }

        return null;
    }

    // Update existing station details.
    public boolean updateStation(
            int stationId,
            String stationCode,
            String stationName) throws SQLException {

        String sql = """
                UPDATE Stations
                SET station_code = ?,
                    station_name = ?
                WHERE station_id = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, stationCode);
            statement.setString(2, stationName);
            statement.setInt(3, stationId);

            return statement.executeUpdate() == 1;
        }
    }

    // Delete a station using its ID.
    public boolean deleteStation(int stationId) throws SQLException {

        String sql = """
                DELETE FROM Stations
                WHERE station_id = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, stationId);

            return statement.executeUpdate() == 1;
        }
    }

    // Convert a database row into a Station object.
    private Station mapStation(ResultSet resultSet) throws SQLException {

        return new Station(
                resultSet.getInt("station_id"),
                resultSet.getString("station_code"),
                resultSet.getString("station_name"));
    }
}
