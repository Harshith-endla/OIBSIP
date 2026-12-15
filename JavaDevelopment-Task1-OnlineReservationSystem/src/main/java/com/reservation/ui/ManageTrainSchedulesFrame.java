
package com.reservation.ui;

import com.reservation.constants.UserRole;
import com.reservation.model.Train;
import com.reservation.model.TrainSchedule;
import com.reservation.model.User;
import com.reservation.service.TrainScheduleService;
import com.reservation.service.TrainService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

public class ManageTrainSchedulesFrame extends JFrame {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE;

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    private static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    private final User user;
    private final TrainScheduleService scheduleService;
    private final TrainService trainService;

    private JTable scheduleTable;
    private DefaultTableModel tableModel;

    public ManageTrainSchedulesFrame(User user) {

        if (user == null || !UserRole.ADMIN.equals(user.getRole())) {
            throw new IllegalArgumentException(
                    "Only administrators can manage train schedules.");
        }

        this.user = user;
        this.scheduleService = new TrainScheduleService();
        this.trainService = new TrainService();

        initializeUI();
        loadSchedules();
    }

    private void initializeUI() {

        setTitle("Online Reservation System - Manage Train Schedules");
        setSize(1150, 620);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);

        JPanel mainPanel = new JPanel(new BorderLayout(15, 15));
        mainPanel.setBorder(new EmptyBorder(20, 25, 20, 25));
        mainPanel.setBackground(Color.WHITE);

        JLabel titleLabel = new JLabel(
                "MANAGE TRAIN SCHEDULES",
                SwingConstants.CENTER);

        titleLabel.setFont(new Font("Arial", Font.BOLD, 22));
        mainPanel.add(titleLabel, BorderLayout.NORTH);

        String[] columns = {
                "Schedule ID",
                "Train Number",
                "Train Name",
                "Service Date",
                "Direction",
                "Departure Date-Time",
                "Outbound Schedule ID"
        };

        tableModel = new DefaultTableModel(columns, 0) {

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        scheduleTable = new JTable(tableModel);
        scheduleTable.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION);
        scheduleTable.setRowHeight(25);

        mainPanel.add(new JScrollPane(scheduleTable), BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(
                new GridLayout(2, 3, 10, 10));

        buttonPanel.setBackground(Color.WHITE);

        JButton addButton = new JButton("Add Schedule");
        JButton configureStopsButton = new JButton("Configure Stops");
        JButton updateButton = new JButton("Update Schedule");
        JButton deleteButton = new JButton("Delete Schedule");
        JButton refreshButton = new JButton("Refresh");
        JButton backButton = new JButton("Back to Dashboard");

        JButton[] buttons = {
                addButton,
                configureStopsButton,
                updateButton,
                deleteButton,
                refreshButton,
                backButton
        };

        for (JButton button : buttons) {
            button.setFont(new Font("Arial", Font.BOLD, 13));
            button.setFocusPainted(false);
            buttonPanel.add(button);
        }

        mainPanel.add(buttonPanel, BorderLayout.SOUTH);
        add(mainPanel);

        addButton.addActionListener(e -> addSchedule());
        configureStopsButton.addActionListener(e -> configureStops());
        updateButton.addActionListener(e -> updateSchedule());
        deleteButton.addActionListener(e -> deleteSchedule());
        refreshButton.addActionListener(e -> loadSchedules());
        backButton.addActionListener(e -> goBack());
    }

    private void loadSchedules() {

        try {

            List<TrainSchedule> schedules = scheduleService.getAllSchedules();

            tableModel.setRowCount(0);

            for (TrainSchedule schedule : schedules) {

                tableModel.addRow(new Object[] {
                        schedule.getScheduleId(),
                        schedule.getTrainNumber(),
                        schedule.getTrainName(),
                        schedule.getServiceDate(),
                        schedule.getDirection(),
                        schedule.getDepartureDateTime(),
                        schedule.getReturnOfScheduleId() == null
                                ? "-"
                                : schedule.getReturnOfScheduleId()
                });
            }

        } catch (SQLException e) {

            showError("Unable to load train schedules.", e);
        }
    }

    private void addSchedule() {

        JComboBox<Train> trainComboBox = createTrainComboBox();

        if (trainComboBox == null) {
            return;
        }

        try {

            ScheduleForm form = new ScheduleForm(
                    trainComboBox,
                    null);

            int choice = JOptionPane.showConfirmDialog(
                    this,
                    form.getPanel(),
                    "Add Train Schedule",
                    JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.PLAIN_MESSAGE);

            if (choice != JOptionPane.OK_OPTION) {
                return;
            }

            Train selectedTrain = form.getSelectedTrain();

            if (selectedTrain == null) {
                throw new IllegalArgumentException(
                        "Please select a train.");
            }

            boolean added = scheduleService.addSchedule(
                    selectedTrain.getTrainId(),
                    form.getServiceDate(),
                    form.getDirection(),
                    form.getDepartureDateTime(),
                    form.getReturnOfScheduleId());

            if (added) {

                JOptionPane.showMessageDialog(
                        this,
                        "Train schedule added successfully.\n"
                                + "Select it and configure its stops before booking.",
                        "Success",
                        JOptionPane.INFORMATION_MESSAGE);

                loadSchedules();
            }

        } catch (IllegalArgumentException e) {

            showValidationError(e);

        } catch (SQLException e) {

            showError("Unable to add train schedule.", e);
        }
    }

    private void configureStops() {

        int selectedRow = scheduleTable.getSelectedRow();

        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(
                    this,
                    "Please select a schedule to configure.",
                    "No Schedule Selected",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        int scheduleId = (int) tableModel.getValueAt(selectedRow, 0);

        TrainSchedule schedule = null;

        try {
            schedule = scheduleService.getScheduleById(scheduleId);

            if (schedule == null) {
                JOptionPane.showMessageDialog(
                        this,
                        "Schedule record was not found.",
                        "Configuration Failed",
                        JOptionPane.WARNING_MESSAGE);
                loadSchedules();
                return;
            }

            ManageScheduleStopsFrame frame = new ManageScheduleStopsFrame(
                    user,
                    schedule);

            frame.setVisible(true);

        } catch (IllegalArgumentException e) {

            if (schedule != null
                    && e.getMessage() != null
                    && e.getMessage().startsWith(
                            "Configure at least two route stations")) {

                int choice = JOptionPane.showConfirmDialog(
                        this,
                        "This train does not have a route yet.\n"
                                + "Configure its stations now?",
                        "Route Required",
                        JOptionPane.YES_NO_OPTION,
                        JOptionPane.QUESTION_MESSAGE);

                if (choice == JOptionPane.YES_OPTION) {
                    ManageStationsRoutesFrame frame = new ManageStationsRoutesFrame(
                            user,
                            schedule.getTrainId());
                    frame.setVisible(true);
                }
            } else {
                showValidationError(e);
            }

        } catch (SQLException e) {
            showError("Unable to configure schedule stops.", e);
        }
    }

    private void updateSchedule() {

        int selectedRow = scheduleTable.getSelectedRow();

        if (selectedRow == -1) {

            JOptionPane.showMessageDialog(
                    this,
                    "Please select a schedule to update.",
                    "No Schedule Selected",
                    JOptionPane.WARNING_MESSAGE);

            return;
        }

        int scheduleId = (int) tableModel.getValueAt(selectedRow, 0);

        try {

            TrainSchedule schedule = scheduleService.getScheduleById(scheduleId);

            if (schedule == null) {

                JOptionPane.showMessageDialog(
                        this,
                        "Schedule record was not found.",
                        "Update Failed",
                        JOptionPane.WARNING_MESSAGE);

                loadSchedules();
                return;
            }

            JComboBox<Train> trainComboBox = createTrainComboBox();

            if (trainComboBox == null) {
                return;
            }

            ScheduleForm form = new ScheduleForm(
                    trainComboBox,
                    schedule);

            int choice = JOptionPane.showConfirmDialog(
                    this,
                    form.getPanel(),
                    "Update Train Schedule",
                    JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.PLAIN_MESSAGE);

            if (choice != JOptionPane.OK_OPTION) {
                return;
            }

            Train selectedTrain = form.getSelectedTrain();

            if (selectedTrain == null) {
                throw new IllegalArgumentException(
                        "Please select a train.");
            }

            boolean updated = scheduleService.updateSchedule(
                    scheduleId,
                    selectedTrain.getTrainId(),
                    form.getServiceDate(),
                    form.getDirection(),
                    form.getDepartureDateTime(),
                    form.getReturnOfScheduleId());

            if (updated) {

                JOptionPane.showMessageDialog(
                        this,
                        "Train schedule updated successfully.",
                        "Success",
                        JOptionPane.INFORMATION_MESSAGE);

                loadSchedules();

            } else {

                JOptionPane.showMessageDialog(
                        this,
                        "Schedule record was not found.",
                        "Update Failed",
                        JOptionPane.WARNING_MESSAGE);
            }

        } catch (IllegalArgumentException e) {

            showValidationError(e);

        } catch (SQLException e) {

            showError("Unable to update train schedule.", e);
        }
    }

    private void deleteSchedule() {

        int selectedRow = scheduleTable.getSelectedRow();

        if (selectedRow == -1) {

            JOptionPane.showMessageDialog(
                    this,
                    "Please select a schedule to delete.",
                    "No Schedule Selected",
                    JOptionPane.WARNING_MESSAGE);

            return;
        }

        int scheduleId = (int) tableModel.getValueAt(selectedRow, 0);

        String trainNumber = tableModel.getValueAt(selectedRow, 1).toString();

        String serviceDate = tableModel.getValueAt(selectedRow, 3).toString();

        int choice = JOptionPane.showConfirmDialog(
                this,
                "Are you sure you want to delete the schedule for train "
                        + trainNumber + " on " + serviceDate + "?",
                "Confirm Delete",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);

        if (choice != JOptionPane.YES_OPTION) {
            return;
        }

        try {

            boolean deleted = scheduleService.deleteSchedule(scheduleId);

            if (deleted) {

                JOptionPane.showMessageDialog(
                        this,
                        "Train schedule deleted successfully.",
                        "Success",
                        JOptionPane.INFORMATION_MESSAGE);

                loadSchedules();

            } else {

                JOptionPane.showMessageDialog(
                        this,
                        "Schedule record was not found.",
                        "Delete Failed",
                        JOptionPane.WARNING_MESSAGE);
            }

        } catch (SQLException e) {

            showError(
                    "Unable to delete this schedule. It may have "
                            + "associated reservations or a linked return schedule.",
                    e);
        }
    }

    private JComboBox<Train> createTrainComboBox() {

        JComboBox<Train> trainComboBox = new JComboBox<>();

        try {

            List<Train> trains = trainService.getAllTrains();

            if (trains.isEmpty()) {

                JOptionPane.showMessageDialog(
                        this,
                        "No trains are available. Please add a train first.",
                        "No Trains Found",
                        JOptionPane.WARNING_MESSAGE);

                return null;
            }

            for (Train train : trains) {
                trainComboBox.addItem(train);
            }

            return trainComboBox;

        } catch (SQLException e) {

            showError("Unable to load train records.", e);
            return null;
        }
    }

    private void selectTrain(
            JComboBox<Train> trainComboBox,
            int trainId) {

        for (int i = 0; i < trainComboBox.getItemCount(); i++) {

            Train train = trainComboBox.getItemAt(i);

            if (train.getTrainId() == trainId) {
                trainComboBox.setSelectedIndex(i);
                return;
            }
        }
    }

    private class ScheduleForm {

        private final JComboBox<Train> trainComboBox;
        private final JTextField serviceDateField;
        private final JComboBox<String> directionComboBox;
        private final JTextField departureTimeField;
        private final JComboBox<TrainSchedule> outboundScheduleComboBox;
        private final JPanel panel;

        private final Integer currentScheduleId;

        ScheduleForm(
                JComboBox<Train> trainComboBox,
                TrainSchedule existingSchedule) throws SQLException {

            this.trainComboBox = trainComboBox;

            this.currentScheduleId = existingSchedule == null
                    ? null
                    : existingSchedule.getScheduleId();

            serviceDateField = new JTextField();
            directionComboBox = new JComboBox<>(
                    new String[] { "OUTBOUND", "RETURN" });
            departureTimeField = new JTextField();
            outboundScheduleComboBox = new JComboBox<>();

            panel = new JPanel(new GridLayout(0, 2, 10, 10));

            panel.add(new JLabel("Select Train:"));
            panel.add(trainComboBox);

            panel.add(new JLabel("Service Date (yyyy-MM-dd):"));
            panel.add(serviceDateField);

            panel.add(new JLabel("Direction:"));
            panel.add(directionComboBox);

            panel.add(new JLabel("Departure Time (HH:mm):"));
            panel.add(departureTimeField);

            panel.add(new JLabel("Outbound Schedule Reference:"));
            panel.add(outboundScheduleComboBox);

            trainComboBox.addActionListener(e -> refreshOutboundSchedules());
            directionComboBox.addActionListener(e -> updateReferenceField());

            if (existingSchedule != null) {

                selectTrain(
                        trainComboBox,
                        existingSchedule.getTrainId());

                String departureDateTime = existingSchedule.getDepartureDateTime();

                try {

                    LocalDateTime dateTime = LocalDateTime.parse(departureDateTime);

                    serviceDateField.setText(
                            dateTime.toLocalDate().format(DATE_FORMAT));

                    departureTimeField.setText(
                            dateTime.toLocalTime().format(TIME_FORMAT));

                } catch (DateTimeParseException e) {

                    throw new IllegalArgumentException(
                            "The existing departure date-time is invalid: "
                                    + departureDateTime);
                }

                directionComboBox.setSelectedItem(
                        existingSchedule.getDirection());
            }

            refreshOutboundSchedules(
                    existingSchedule == null
                            ? null
                            : existingSchedule.getReturnOfScheduleId());

            updateReferenceField();
        }

        private JPanel getPanel() {
            return panel;
        }

        private Train getSelectedTrain() {
            return (Train) trainComboBox.getSelectedItem();
        }

        private String getServiceDate() {

            String value = serviceDateField.getText().trim();

            try {
                return LocalDate.parse(value, DATE_FORMAT).format(DATE_FORMAT);
            } catch (DateTimeParseException e) {
                throw new IllegalArgumentException(
                        "Please enter the service date in yyyy-MM-dd format.");
            }
        }

        private String getDirection() {
            return (String) directionComboBox.getSelectedItem();
        }

        private String getDepartureDateTime() {

            LocalDate serviceDate;

            try {

                serviceDate = LocalDate.parse(
                        getServiceDate(),
                        DATE_FORMAT);

            } catch (DateTimeParseException e) {

                throw new IllegalArgumentException(
                        "Please enter a valid service date in yyyy-MM-dd format.");
            }

            LocalTime departureTime;

            try {

                departureTime = LocalTime.parse(
                        departureTimeField.getText().trim(),
                        TIME_FORMAT);

            } catch (DateTimeParseException e) {

                throw new IllegalArgumentException(
                        "Please enter the departure time in HH:mm format, "
                                + "for example 18:30.");
            }

            return LocalDateTime.of(
                    serviceDate,
                    departureTime).format(DATE_TIME_FORMAT);
        }

        private Integer getReturnOfScheduleId() {

            if (!"RETURN".equals(getDirection())) {
                return null;
            }

            TrainSchedule selected = (TrainSchedule) outboundScheduleComboBox.getSelectedItem();

            if (selected == null) {
                throw new IllegalArgumentException(
                        "No completed outbound schedule is available. "
                                + "Configure every outbound stop, including "
                                + "the terminal arrival time, before adding a return.");
            }

            return selected.getScheduleId();
        }

        private void updateReferenceField() {

            boolean isReturn = "RETURN".equals(getDirection());

            outboundScheduleComboBox.setEnabled(isReturn);
        }

        private void refreshOutboundSchedules() {
            refreshOutboundSchedules(null);
        }

        private void refreshOutboundSchedules(Integer preferredScheduleId) {

            outboundScheduleComboBox.removeAllItems();

            Train selectedTrain = getSelectedTrain();

            if (selectedTrain == null) {
                return;
            }

            try {

                List<TrainSchedule> schedules = scheduleService.getAllSchedules();

                for (TrainSchedule schedule : schedules) {

                    boolean isSameTrain = schedule.getTrainId() == selectedTrain.getTrainId();

                    boolean isOutbound = "OUTBOUND".equals(
                            schedule.getDirection());

                    boolean isNotCurrentSchedule = currentScheduleId == null
                            || schedule.getScheduleId() != currentScheduleId;

                    if (isSameTrain && isOutbound && isNotCurrentSchedule) {

                        outboundScheduleComboBox.addItem(schedule);

                        if (preferredScheduleId != null
                                && schedule.getScheduleId() == preferredScheduleId) {

                            outboundScheduleComboBox.setSelectedItem(schedule);
                        }
                    }
                }

            } catch (SQLException e) {

                showError(
                        "Unable to load outbound schedule references.",
                        e);
            }
        }
    }

    private void goBack() {

        AdminDashboardFrame dashboard = new AdminDashboardFrame(user);

        dashboard.setVisible(true);
        dispose();
    }

    private void showValidationError(IllegalArgumentException e) {

        JOptionPane.showMessageDialog(
                this,
                e.getMessage(),
                "Invalid Schedule Details",
                JOptionPane.WARNING_MESSAGE);
    }

    private void showError(String message, SQLException e) {

        JOptionPane.showMessageDialog(
                this,
                message + "\n" + e.getMessage(),
                "Database Error",
                JOptionPane.ERROR_MESSAGE);
    }
}