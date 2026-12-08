
package com.reservation.repository;

import com.reservation.database.DatabaseConnection;
import com.reservation.model.TrainRouteStation;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class TrainRouteStationRepository {

    // Add a station to a train's fixed route.
    public boolean addRouteStation(TrainRouteStation routeStation)
            throws SQLException {

        String sql = """
                INSERT INTO Train_Route_Stations (
                    train_id,
                    station_id,
                    stop_sequence,
                    distance_from_start_km
                )
                VALUES (?, ?, ?, ?)
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, routeStation.getTrainId());
            statement.setInt(2, routeStation.getStationId());
            statement.setInt(3, routeStation.getStopSequence());
            statement.setLong(4, routeStation.getDistanceFromStartKm());

            return statement.executeUpdate() == 1;
        }
    }

    // Retrieve all stations in a train's route.
    public List<TrainRouteStation> getRouteByTrainId(int trainId)
            throws SQLException {

        List<TrainRouteStation> routeStations = new ArrayList<>();

        String sql = """
                SELECT
                    trs.train_route_station_id,
                    trs.train_id,
                    trs.station_id,
                    s.station_code,
                    s.station_name,
                    trs.stop_sequence,
                    trs.distance_from_start_km
                FROM Train_Route_Stations trs
                INNER JOIN Stations s
                    ON trs.station_id = s.station_id
                WHERE trs.train_id = ?
                ORDER BY trs.stop_sequence
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, trainId);

            try (ResultSet resultSet = statement.executeQuery()) {

                while (resultSet.next()) {
                    routeStations.add(mapRouteStation(resultSet));
                }
            }
        }

        return routeStations;
    }

    // Check whether a station already exists in a train's route.
    public boolean existsByTrainIdAndStationId(
            int trainId,
            int stationId) throws SQLException {

        String sql = """
                SELECT 1
                FROM Train_Route_Stations
                WHERE train_id = ?
                  AND station_id = ?
                LIMIT 1
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, trainId);
            statement.setInt(2, stationId);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    // Remove a station from a train's route.
    public boolean deleteRouteStation(int trainRouteStationId)
            throws SQLException {

        String sql = """
                DELETE FROM Train_Route_Stations
                WHERE train_route_station_id = ?
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, trainRouteStationId);

            return statement.executeUpdate() == 1;
        }
    }

    // Convert a database row into a TrainRouteStation object.
    private TrainRouteStation mapRouteStation(ResultSet resultSet)
            throws SQLException {

        return new TrainRouteStation(
                resultSet.getInt("train_route_station_id"),
                resultSet.getInt("train_id"),
                resultSet.getInt("station_id"),
                resultSet.getString("station_code"),
                resultSet.getString("station_name"),
                resultSet.getInt("stop_sequence"),
                resultSet.getLong("distance_from_start_km"));
    }
}
