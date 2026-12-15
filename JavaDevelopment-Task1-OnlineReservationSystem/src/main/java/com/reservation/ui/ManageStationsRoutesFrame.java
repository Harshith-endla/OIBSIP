package com.reservation.ui;

import com.reservation.constants.UserRole;
import com.reservation.model.Station;
import com.reservation.model.Train;
import com.reservation.model.TrainRouteStation;
import com.reservation.model.User;
import com.reservation.service.StationService;
import com.reservation.service.TrainRouteStationService;
import com.reservation.service.TrainService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;
import java.util.List;

/**
 * Allows administrators to create stations and assemble a train's fixed route.
 */
public class ManageStationsRoutesFrame extends JFrame {

    private final StationService stationService = new StationService();
    private final TrainRouteStationService routeService = new TrainRouteStationService();
    private final TrainService trainService = new TrainService();

    private final JComboBox<Train> trainComboBox = new JComboBox<>();
    private final DefaultTableModel stationModel = readOnlyModel(
            new String[] { "Station ID", "Code", "Station Name" });
    private final DefaultTableModel routeModel = readOnlyModel(
            new String[] { "Route ID", "Stop", "Code", "Station", "Distance (km)" });
    private final JTable stationTable = new JTable(stationModel);
    private final JTable routeTable = new JTable(routeModel);

    public ManageStationsRoutesFrame(User user) {
        this(user, null);
    }

    public ManageStationsRoutesFrame(User user, Integer preferredTrainId) {

        if (user == null || !UserRole.ADMIN.equals(user.getRole())) {
            throw new IllegalArgumentException(
                    "Only administrators can manage stations and routes.");
        }

        initializeUI();
        loadData(preferredTrainId);
    }

    private void initializeUI() {

        setTitle("Online Reservation System - Manage Stations and Routes");
        setSize(1000, 650);
        setMinimumSize(new Dimension(820, 540));
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel mainPanel = new JPanel(new BorderLayout(12, 12));
        mainPanel.setBorder(new EmptyBorder(18, 20, 18, 20));

        JLabel title = new JLabel(
                "MANAGE STATIONS AND TRAIN ROUTES",
                SwingConstants.CENTER);
        title.setFont(new Font("Arial", Font.BOLD, 21));

        JLabel help = new JLabel(
                "Create stations, select a train, then add stations in travel order. "
                        + "The first stop is 0 km; later distances are cumulative.",
                SwingConstants.CENTER);

        JPanel heading = new JPanel(new GridLayout(2, 1, 4, 4));
        heading.add(title);
        heading.add(help);
        mainPanel.add(heading, BorderLayout.NORTH);

        stationTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        routeTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        stationTable.setRowHeight(24);
        routeTable.setRowHeight(24);

        JPanel stationsPanel = new JPanel(new BorderLayout(8, 8));
        stationsPanel.setBorder(BorderFactory.createTitledBorder("Available Stations"));
        stationsPanel.add(new JScrollPane(stationTable), BorderLayout.CENTER);

        JButton addStationButton = new JButton("Add Station");
        JButton addToRouteButton = new JButton("Add Selected Station to Route");
        JPanel stationButtons = new JPanel(new GridLayout(1, 2, 8, 8));
        stationButtons.add(addStationButton);
        stationButtons.add(addToRouteButton);
        stationsPanel.add(stationButtons, BorderLayout.SOUTH);

        JPanel routePanel = new JPanel(new BorderLayout(8, 8));
        routePanel.setBorder(BorderFactory.createTitledBorder("Selected Train Route"));

        JPanel trainPanel = new JPanel(new BorderLayout(8, 8));
        trainPanel.add(new JLabel("Train:"), BorderLayout.WEST);
        trainPanel.add(trainComboBox, BorderLayout.CENTER);
        routePanel.add(trainPanel, BorderLayout.NORTH);
        routePanel.add(new JScrollPane(routeTable), BorderLayout.CENTER);

        JButton removeButton = new JButton("Remove Last Route Stop");
        routePanel.add(removeButton, BorderLayout.SOUTH);

        JSplitPane splitPane = new JSplitPane(
                JSplitPane.HORIZONTAL_SPLIT,
                stationsPanel,
                routePanel);
        splitPane.setResizeWeight(0.46);
        mainPanel.add(splitPane, BorderLayout.CENTER);

        JButton refreshButton = new JButton("Refresh");
        JButton doneButton = new JButton("Done - Return to Schedules");
        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottomPanel.add(refreshButton);
        bottomPanel.add(doneButton);
        mainPanel.add(bottomPanel, BorderLayout.SOUTH);

        addStationButton.addActionListener(event -> addStation());
        addToRouteButton.addActionListener(event -> addSelectedStationToRoute());
        removeButton.addActionListener(event -> removeLastRouteStop());
        refreshButton.addActionListener(event -> loadData(getSelectedTrainId()));
        doneButton.addActionListener(event -> dispose());
        trainComboBox.addActionListener(event -> loadRoute());

        setContentPane(mainPanel);
    }

    private void loadData(Integer preferredTrainId) {

        try {
            trainComboBox.removeAllItems();
            for (Train train : trainService.getAllTrains()) {
                trainComboBox.addItem(train);
                if (preferredTrainId != null
                        && train.getTrainId() == preferredTrainId) {
                    trainComboBox.setSelectedItem(train);
                }
            }

            loadStations();
            loadRoute();
        } catch (SQLException exception) {
            showDatabaseError("Unable to load stations and routes.", exception);
        }
    }

    private void loadStations() throws SQLException {

        stationModel.setRowCount(0);
        for (Station station : stationService.getAllStations()) {
            stationModel.addRow(new Object[] {
                    station.getStationId(),
                    station.getStationCode(),
                    station.getStationName()
            });
        }
    }

    private void loadRoute() {

        routeModel.setRowCount(0);
        Train train = (Train) trainComboBox.getSelectedItem();
        if (train == null) {
            return;
        }

        try {
            for (TrainRouteStation stop : routeService.getRouteByTrainId(train.getTrainId())) {
                routeModel.addRow(new Object[] {
                        stop.getTrainRouteStationId(),
                        stop.getStopSequence(),
                        stop.getStationCode(),
                        stop.getStationName(),
                        stop.getDistanceFromStartKm()
                });
            }
        } catch (SQLException exception) {
            showDatabaseError("Unable to load the selected train route.", exception);
        }
    }

    private void addStation() {

        JTextField codeField = new JTextField();
        JTextField nameField = new JTextField();
        JPanel panel = new JPanel(new GridLayout(2, 2, 8, 8));
        panel.add(new JLabel("Station Code (for example PLA):"));
        panel.add(codeField);
        panel.add(new JLabel("Station Name (for example Place A):"));
        panel.add(nameField);

        int choice = JOptionPane.showConfirmDialog(
                this,
                panel,
                "Add Station",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);

        if (choice != JOptionPane.OK_OPTION) {
            return;
        }

        try {
            stationService.addStation(codeField.getText(), nameField.getText());
            loadStations();
        } catch (IllegalArgumentException exception) {
            showValidationError(exception.getMessage());
        } catch (SQLException exception) {
            showDatabaseError("Unable to add the station.", exception);
        }
    }

    private void addSelectedStationToRoute() {

        Train train = (Train) trainComboBox.getSelectedItem();
        int stationRow = stationTable.getSelectedRow();

        if (train == null || stationRow == -1) {
            showValidationError("Select both a train and an available station.");
            return;
        }

        try {
            List<TrainRouteStation> route = routeService.getRouteByTrainId(train.getTrainId());
            int sequence = route.size() + 1;
            long distance = 0;

            if (!route.isEmpty()) {
                String value = JOptionPane.showInputDialog(
                        this,
                        "Enter the cumulative distance from the first station (km):",
                        "Add Route Stop " + sequence,
                        JOptionPane.QUESTION_MESSAGE);

                if (value == null) {
                    return;
                }
                try {
                    distance = Long.parseLong(value.trim());
                } catch (NumberFormatException exception) {
                    throw new IllegalArgumentException(
                            "Distance must be a whole number of kilometres.");
                }
            }

            int stationId = (int) stationModel.getValueAt(stationRow, 0);
            routeService.addRouteStation(
                    train.getTrainId(), stationId, sequence, distance);
            loadRoute();
        } catch (IllegalArgumentException exception) {
            showValidationError(exception.getMessage());
        } catch (SQLException exception) {
            showDatabaseError("Unable to add the station to this route.", exception);
        }
    }

    private void removeLastRouteStop() {

        int row = routeTable.getSelectedRow();
        if (row == -1) {
            showValidationError("Select the last route stop to remove.");
            return;
        }

        if (row != routeModel.getRowCount() - 1) {
            showValidationError(
                    "Only the last route stop can be removed, so the stop order stays valid.");
            return;
        }

        int choice = JOptionPane.showConfirmDialog(
                this,
                "Remove the last station from this route?",
                "Confirm Route Change",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);

        if (choice != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            int routeStationId = (int) routeModel.getValueAt(row, 0);
            routeService.deleteRouteStation(routeStationId);
            loadRoute();
        } catch (IllegalArgumentException exception) {
            showValidationError(exception.getMessage());
        } catch (SQLException exception) {
            showDatabaseError("Unable to remove the route stop.", exception);
        }
    }

    private Integer getSelectedTrainId() {
        Train train = (Train) trainComboBox.getSelectedItem();
        return train == null ? null : train.getTrainId();
    }

    private void showValidationError(String message) {
        JOptionPane.showMessageDialog(
                this, message, "Invalid Route Details", JOptionPane.WARNING_MESSAGE);
    }

    private void showDatabaseError(String message, SQLException exception) {
        JOptionPane.showMessageDialog(
                this,
                message + "\n" + exception.getMessage(),
                "Database Error",
                JOptionPane.ERROR_MESSAGE);
    }

    private static DefaultTableModel readOnlyModel(String[] columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }
}