package com.reservation.ui;

import com.reservation.constants.UserRole;
import com.reservation.model.ScheduleStop;
import com.reservation.model.TrainRouteStation;
import com.reservation.model.TrainSchedule;
import com.reservation.model.User;
import com.reservation.service.ScheduleStopService;
import com.reservation.service.TrainRouteStationService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ManageScheduleStopsFrame extends JFrame {

    private static final DateTimeFormatter INPUT_FORMAT = DateTimeFormatter
            .ofPattern("uuuu-MM-dd HH:mm")
            .withResolverStyle(ResolverStyle.STRICT);

    private final TrainSchedule schedule;
    private final ScheduleStopService stopService;
    private final List<TrainRouteStation> route;

    private final List<JTextField> arrivalFields = new ArrayList<>();
    private final List<JTextField> departureFields = new ArrayList<>();

    public ManageScheduleStopsFrame(
            User user,
            TrainSchedule schedule) throws SQLException {

        if (user == null || !UserRole.ADMIN.equals(user.getRole())) {
            throw new IllegalArgumentException(
                    "Only administrators can configure schedule stops.");
        }

        if (schedule == null) {
            throw new IllegalArgumentException("Schedule is required.");
        }

        this.schedule = schedule;
        this.stopService = new ScheduleStopService();

        TrainRouteStationService routeService = new TrainRouteStationService();
        this.route = new ArrayList<>(
                routeService.getRouteByTrainId(schedule.getTrainId()));

        if (route.size() < 2) {
            throw new IllegalArgumentException(
                    "Configure at least two route stations before setting a timetable.");
        }

        if ("RETURN".equals(schedule.getDirection())) {
            Collections.reverse(route);
        }

        initializeUI(stopService.getStopsByScheduleId(schedule.getScheduleId()));
    }

    private void initializeUI(List<ScheduleStop> existingStops) {

        setTitle("Configure Schedule Stops");
        setSize(900, 600);
        setMinimumSize(new Dimension(760, 500));
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel mainPanel = new JPanel(new BorderLayout(12, 12));
        mainPanel.setBorder(new EmptyBorder(18, 20, 18, 20));

        JLabel heading = new JLabel(
                "Configure Stops: " + schedule.getTrainNumber()
                        + " - " + schedule.getTrainName(),
                SwingConstants.CENTER);
        heading.setFont(new Font("Arial", Font.BOLD, 20));

        JLabel instructions = new JLabel(
                "Enter date and time as yyyy-MM-dd HH:mm. "
                        + "The first departure must match "
                        + formatScheduleDeparture() + ".",
                SwingConstants.CENTER);

        JPanel headingPanel = new JPanel(new GridLayout(2, 1, 4, 4));
        headingPanel.add(heading);
        headingPanel.add(instructions);
        mainPanel.add(headingPanel, BorderLayout.NORTH);

        Map<Integer, ScheduleStop> stopsBySequence = new HashMap<>();

        for (ScheduleStop stop : existingStops) {
            stopsBySequence.put(stop.getStopSequence(), stop);
        }

        JPanel stopPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 8, 6, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        addHeader(stopPanel, gbc, 0, "Stop");
        addHeader(stopPanel, gbc, 1, "Station");
        addHeader(stopPanel, gbc, 2, "Arrival");
        addHeader(stopPanel, gbc, 3, "Departure");

        for (int index = 0; index < route.size(); index++) {

            int sequence = index + 1;
            TrainRouteStation station = route.get(index);
            ScheduleStop existingStop = stopsBySequence.get(sequence);

            JTextField arrivalField = new JTextField(17);
            JTextField departureField = new JTextField(17);

            if (existingStop != null) {
                setDateTime(arrivalField, existingStop.getArrivalDatetime());
                setDateTime(departureField, existingStop.getDepartureDatetime());
            }

            if (index == 0) {
                arrivalField.setText("N/A");
                arrivalField.setEnabled(false);
                departureField.setText(formatScheduleDeparture());
            }

            if (index == route.size() - 1) {
                departureField.setText("N/A");
                departureField.setEnabled(false);
            }

            arrivalFields.add(arrivalField);
            departureFields.add(departureField);

            gbc.gridy = sequence;
            gbc.gridx = 0;
            gbc.weightx = 0;
            stopPanel.add(new JLabel(String.valueOf(sequence)), gbc);

            gbc.gridx = 1;
            gbc.weightx = 1;
            stopPanel.add(new JLabel(
                    station.getStationCode() + " - "
                            + station.getStationName()),
                    gbc);

            gbc.gridx = 2;
            gbc.weightx = 0.6;
            stopPanel.add(arrivalField, gbc);

            gbc.gridx = 3;
            stopPanel.add(departureField, gbc);
        }

        JScrollPane scrollPane = new JScrollPane(stopPanel);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        mainPanel.add(scrollPane, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton saveButton = new JButton("Save Stops");
        JButton closeButton = new JButton("Close");

        saveButton.addActionListener(event -> saveStops());
        closeButton.addActionListener(event -> dispose());

        buttonPanel.add(saveButton);
        buttonPanel.add(closeButton);
        mainPanel.add(buttonPanel, BorderLayout.SOUTH);

        setContentPane(mainPanel);
    }

    private void addHeader(
            JPanel panel,
            GridBagConstraints gbc,
            int column,
            String text) {

        gbc.gridx = column;
        gbc.gridy = 0;
        gbc.weightx = column == 1 ? 1 : 0.5;

        JLabel label = new JLabel(text);
        label.setFont(new Font("Arial", Font.BOLD, 13));
        panel.add(label, gbc);
    }

    private void saveStops() {

        try {
            List<ScheduleStop> stops = collectStops();

            stopService.configureScheduleStops(
                    schedule.getScheduleId(),
                    stops);

            JOptionPane.showMessageDialog(
                    this,
                    "Schedule stops saved successfully. The schedule is now available for booking.",
                    "Stops Saved",
                    JOptionPane.INFORMATION_MESSAGE);

            dispose();

        } catch (IllegalArgumentException exception) {
            JOptionPane.showMessageDialog(
                    this,
                    exception.getMessage(),
                    "Invalid Stop Details",
                    JOptionPane.WARNING_MESSAGE);

        } catch (SQLException exception) {
            JOptionPane.showMessageDialog(
                    this,
                    "Unable to save schedule stops.\n" + exception.getMessage(),
                    "Database Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private List<ScheduleStop> collectStops() {

        List<ScheduleStop> stops = new ArrayList<>();

        for (int index = 0; index < route.size(); index++) {

            int sequence = index + 1;
            boolean firstStop = index == 0;
            boolean finalStop = index == route.size() - 1;

            LocalDateTime arrival = firstStop
                    ? null
                    : parseDateTime(
                            arrivalFields.get(index).getText(),
                            "arrival",
                            sequence);

            LocalDateTime departure = finalStop
                    ? null
                    : parseDateTime(
                            departureFields.get(index).getText(),
                            "departure",
                            sequence);

            stops.add(new ScheduleStop(
                    schedule.getScheduleId(),
                    route.get(index).getStationId(),
                    sequence,
                    arrival,
                    departure));
        }

        return stops;
    }

    private LocalDateTime parseDateTime(
            String value,
            String fieldName,
            int sequence) {

        try {
            return LocalDateTime.parse(value.trim(), INPUT_FORMAT);
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException(
                    "Enter a valid " + fieldName + " for stop "
                            + sequence + " using yyyy-MM-dd HH:mm.");
        }
    }

    private void setDateTime(JTextField field, LocalDateTime value) {
        if (value != null) {
            field.setText(value.format(INPUT_FORMAT));
        }
    }

    private String formatScheduleDeparture() {
        try {
            return LocalDateTime.parse(schedule.getDepartureDateTime())
                    .format(INPUT_FORMAT);
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException(
                    "The schedule departure date-time is invalid.");
        }
    }
}