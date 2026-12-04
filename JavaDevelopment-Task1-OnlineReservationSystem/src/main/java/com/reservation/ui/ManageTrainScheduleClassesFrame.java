package com.reservation.ui;

import com.reservation.model.TrainSchedule;
import com.reservation.model.TrainScheduleClass;
import com.reservation.model.User;
import com.reservation.constants.UserRole;
import com.reservation.service.TrainScheduleClassService;
import com.reservation.service.TrainScheduleService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;
import java.util.List;

public class ManageTrainScheduleClassesFrame extends JFrame {

    private static final String[] SUPPORTED_CLASS_TYPES = {
            "1A", "2A", "3A", "3E",
            "SL", "CC", "EC", "2S",
            "FC", "EA", "EV", "VS"
    };

    private final User user;
    private final TrainScheduleService scheduleService;
    private final TrainScheduleClassService classService;

    private JComboBox<TrainSchedule> scheduleComboBox;
    private JTable classTable;
    private DefaultTableModel tableModel;

    public ManageTrainScheduleClassesFrame(User user) {

        if (user == null || !UserRole.ADMIN.equals(user.getRole())) {
            throw new IllegalArgumentException(
                    "Only administrators can manage train schedule classes.");
        }

        this.user = user;
        this.scheduleService = new TrainScheduleService();
        this.classService = new TrainScheduleClassService();

        initializeUI();
        loadSchedules();
    }

    // Configure the schedule class management window.
    private void initializeUI() {

        setTitle("Online Reservation System - Manage Schedule Classes");
        setSize(1050, 600);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);

        JPanel mainPanel = new JPanel(new BorderLayout(15, 15));
        mainPanel.setBorder(new EmptyBorder(20, 25, 20, 25));
        mainPanel.setBackground(Color.WHITE);

        JLabel titleLabel = new JLabel(
                "MANAGE TRAIN SCHEDULE CLASSES",
                SwingConstants.CENTER);

        titleLabel.setFont(new Font("Arial", Font.BOLD, 22));

        mainPanel.add(titleLabel, BorderLayout.NORTH);

        // Schedule selection panel.
        JPanel selectionPanel = new JPanel(
                new FlowLayout(FlowLayout.LEFT, 10, 10));

        selectionPanel.setBackground(Color.WHITE);

        selectionPanel.add(new JLabel("Select Train Schedule:"));

        scheduleComboBox = new JComboBox<>();
        scheduleComboBox.setPreferredSize(new Dimension(600, 30));

        selectionPanel.add(scheduleComboBox);

        // Class table.
        String[] columns = {
                "Class ID",
                "Class Type",
                "Total Seats",
                "Available Seats",
                "Fare Per Seat"
        };

        tableModel = new DefaultTableModel(columns, 0) {

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        classTable = new JTable(tableModel);
        classTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        classTable.setRowHeight(25);

        JPanel centerPanel = new JPanel(new BorderLayout(10, 10));
        centerPanel.setBackground(Color.WHITE);

        centerPanel.add(selectionPanel, BorderLayout.NORTH);
        centerPanel.add(new JScrollPane(classTable), BorderLayout.CENTER);

        mainPanel.add(centerPanel, BorderLayout.CENTER);

        // Action buttons.
        JPanel buttonPanel = new JPanel(
                new GridLayout(2, 3, 10, 10));

        buttonPanel.setBackground(Color.WHITE);

        JButton addButton = new JButton("Add Class");
        JButton updateButton = new JButton("Update Class");
        JButton deleteButton = new JButton("Delete Class");
        JButton refreshButton = new JButton("Refresh");
        JButton backButton = new JButton("Back to Dashboard");

        JButton[] buttons = {
                addButton,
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

        // Event handlers.
        scheduleComboBox.addActionListener(
                e -> loadScheduleClasses());

        addButton.addActionListener(e -> addClass());
        updateButton.addActionListener(e -> updateClass());
        deleteButton.addActionListener(e -> deleteClass());
        refreshButton.addActionListener(e -> refreshData());
        backButton.addActionListener(e -> goBack());
    }

    // Load all train schedules into the dropdown.
    private void loadSchedules() {

        try {

            List<TrainSchedule> schedules = scheduleService.getAllSchedules();

            scheduleComboBox.removeAllItems();

            for (TrainSchedule schedule : schedules) {
                scheduleComboBox.addItem(schedule);
            }

            if (schedules.isEmpty()) {

                tableModel.setRowCount(0);

                JOptionPane.showMessageDialog(
                        this,
                        "No train schedules found. Please add a schedule first.",
                        "No Schedules Found",
                        JOptionPane.INFORMATION_MESSAGE);
            }

        } catch (SQLException e) {

            showError("Unable to load train schedules.", e);
        }
    }

    // Load classes belonging to the selected schedule.
    private void loadScheduleClasses() {

        TrainSchedule selectedSchedule = (TrainSchedule) scheduleComboBox.getSelectedItem();

        tableModel.setRowCount(0);

        if (selectedSchedule == null) {
            return;
        }

        try {

            List<TrainScheduleClass> classes = classService.getClassesByScheduleId(
                    selectedSchedule.getScheduleId());

            for (TrainScheduleClass scheduleClass : classes) {

                tableModel.addRow(new Object[] {
                        scheduleClass.getScheduleClassId(),
                        scheduleClass.getClassType(),
                        scheduleClass.getTotalSeats(),
                        scheduleClass.getAvailableSeats(),
                        scheduleClass.getFarePerSeat()
                });
            }

        } catch (SQLException e) {

            showError("Unable to load schedule classes.", e);

        } catch (IllegalArgumentException e) {

            showWarning(e.getMessage());
        }
    }

    // Add a class to the selected schedule.
    private void addClass() {

        TrainSchedule selectedSchedule = (TrainSchedule) scheduleComboBox.getSelectedItem();

        if (selectedSchedule == null) {
            showWarning("Please select a train schedule first.");
            return;
        }

        JComboBox<String> classTypeComboBox = new JComboBox<>(SUPPORTED_CLASS_TYPES);

        JTextField totalSeatsField = new JTextField();
        JTextField fareField = new JTextField();

        JPanel formPanel = createClassForm(
                classTypeComboBox,
                totalSeatsField,
                fareField);

        int choice = JOptionPane.showConfirmDialog(
                this,
                formPanel,
                "Add Train Schedule Class",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);

        if (choice != JOptionPane.OK_OPTION) {
            return;
        }

        try {

            int totalSeats = Integer.parseInt(
                    totalSeatsField.getText().trim());

            double fare = Double.parseDouble(
                    fareField.getText().trim());

            String classType = (String) classTypeComboBox.getSelectedItem();

            boolean added = classService.addScheduleClass(
                    selectedSchedule.getScheduleId(),
                    classType,
                    totalSeats,
                    fare);

            if (added) {

                JOptionPane.showMessageDialog(
                        this,
                        "Train schedule class added successfully.",
                        "Success",
                        JOptionPane.INFORMATION_MESSAGE);

                loadScheduleClasses();

            } else {

                showWarning("Schedule class could not be added.");
            }

        } catch (NumberFormatException e) {

            showWarning(
                    "Total seats must be a whole number and fare must be numeric.");

        } catch (IllegalArgumentException e) {

            showWarning(e.getMessage());

        } catch (SQLException e) {

            showError("Unable to add schedule class.", e);
        }
    }

    // Update the selected schedule class.
    private void updateClass() {

        int selectedRow = classTable.getSelectedRow();

        if (selectedRow == -1) {
            showWarning("Please select a class to update.");
            return;
        }

        int scheduleClassId = (int) tableModel.getValueAt(selectedRow, 0);

        try {

            TrainScheduleClass existingClass = classService.getScheduleClassById(scheduleClassId);

            if (existingClass == null) {
                showWarning("Selected schedule class was not found.");
                loadScheduleClasses();
                return;
            }

            JComboBox<String> classTypeComboBox = new JComboBox<>(SUPPORTED_CLASS_TYPES);

            classTypeComboBox.setSelectedItem(
                    existingClass.getClassType());

            JTextField totalSeatsField = new JTextField(
                    String.valueOf(existingClass.getTotalSeats()));

            JTextField fareField = new JTextField(
                    String.valueOf(existingClass.getFarePerSeat()));

            JPanel formPanel = createClassForm(
                    classTypeComboBox,
                    totalSeatsField,
                    fareField);

            int choice = JOptionPane.showConfirmDialog(
                    this,
                    formPanel,
                    "Update Train Schedule Class",
                    JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.PLAIN_MESSAGE);

            if (choice != JOptionPane.OK_OPTION) {
                return;
            }

            int totalSeats = Integer.parseInt(
                    totalSeatsField.getText().trim());

            double fare = Double.parseDouble(
                    fareField.getText().trim());

            String classType = (String) classTypeComboBox.getSelectedItem();

            boolean updated = classService.updateScheduleClass(
                    scheduleClassId,
                    classType,
                    totalSeats,
                    fare);

            if (updated) {

                JOptionPane.showMessageDialog(
                        this,
                        "Train schedule class updated successfully.",
                        "Success",
                        JOptionPane.INFORMATION_MESSAGE);

                loadScheduleClasses();

            } else {

                showWarning("Schedule class could not be updated.");
            }

        } catch (NumberFormatException e) {

            showWarning(
                    "Total seats must be a whole number and fare must be numeric.");

        } catch (IllegalArgumentException e) {

            showWarning(e.getMessage());

        } catch (SQLException e) {

            showError("Unable to update schedule class.", e);
        }
    }

    // Delete the selected schedule class.
    private void deleteClass() {

        int selectedRow = classTable.getSelectedRow();

        if (selectedRow == -1) {
            showWarning("Please select a class to delete.");
            return;
        }

        int scheduleClassId = (int) tableModel.getValueAt(selectedRow, 0);

        String classType = tableModel.getValueAt(selectedRow, 1).toString();

        int choice = JOptionPane.showConfirmDialog(
                this,
                "Are you sure you want to delete class "
                        + classType + "?",
                "Confirm Delete",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);

        if (choice != JOptionPane.YES_OPTION) {
            return;
        }

        try {

            boolean deleted = classService.deleteScheduleClass(scheduleClassId);

            if (deleted) {

                JOptionPane.showMessageDialog(
                        this,
                        "Schedule class deleted successfully.",
                        "Success",
                        JOptionPane.INFORMATION_MESSAGE);

                loadScheduleClasses();

            } else {

                showWarning("Schedule class could not be deleted.");
            }

        } catch (IllegalArgumentException e) {

            showWarning(e.getMessage());

        } catch (SQLException e) {

            showError(
                    "Unable to delete schedule class. It may have existing bookings.",
                    e);
        }
    }

    // Refresh schedules and their class records.
    private void refreshData() {
        loadSchedules();
        loadScheduleClasses();
    }

    // Build the class input form.
    private JPanel createClassForm(
            JComboBox<String> classTypeComboBox,
            JTextField totalSeatsField,
            JTextField fareField) {

        JPanel formPanel = new JPanel(
                new GridLayout(0, 2, 10, 10));

        formPanel.add(new JLabel("Train Class:"));
        formPanel.add(classTypeComboBox);

        formPanel.add(new JLabel("Total Seats:"));
        formPanel.add(totalSeatsField);

        formPanel.add(new JLabel("Fare Per Seat:"));
        formPanel.add(fareField);

        return formPanel;
    }

    // Return to the administrator dashboard.
    private void goBack() {

        AdminDashboardFrame dashboard = new AdminDashboardFrame(user);

        dashboard.setVisible(true);
        dispose();
    }

    // Show a warning message.
    private void showWarning(String message) {

        JOptionPane.showMessageDialog(
                this,
                message,
                "Invalid Details",
                JOptionPane.WARNING_MESSAGE);
    }

    // Show database errors.
    private void showError(String message, SQLException e) {

        JOptionPane.showMessageDialog(
                this,
                message + "\n" + e.getMessage(),
                "Database Error",
                JOptionPane.ERROR_MESSAGE);
    }
}
