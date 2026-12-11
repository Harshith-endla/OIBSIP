
package com.reservation.ui;

import com.reservation.constants.UserRole;
import com.reservation.model.Train;
import com.reservation.model.TrainClass;
import com.reservation.model.User;
import com.reservation.service.TrainService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.sql.SQLException;

public class ManageTrainsFrame extends JFrame {

    private static final String[] VALID_CLASS_TYPES = {
            "1A", "2A", "3A", "3E", "SL", "CC",
            "EC", "2S", "FC", "EA", "EV", "VS"
    };

    private final User user;
    private final TrainService trainService;

    private JTable trainTable;
    private DefaultTableModel tableModel;

    public ManageTrainsFrame(User user) {

        if (user == null || !UserRole.ADMIN.equals(user.getRole())) {
            throw new IllegalArgumentException(
                    "Only administrators can manage trains.");
        }

        this.user = user;
        this.trainService = new TrainService();

        initializeUI();
        loadTrains();
    }

    // Configures the train management window.
    private void initializeUI() {

        setTitle("Online Reservation System - Manage Trains");
        setSize(850, 550);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);

        JPanel mainPanel = new JPanel(new BorderLayout(15, 15));
        mainPanel.setBorder(new EmptyBorder(20, 25, 20, 25));
        mainPanel.setBackground(Color.WHITE);

        JLabel titleLabel = new JLabel(
                "MANAGE TRAINS",
                SwingConstants.CENTER);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 22));

        mainPanel.add(titleLabel, BorderLayout.NORTH);

        // Train table.
        String[] columns = {
                "Train ID",
                "Train Number",
                "Train Name"
        };

        tableModel = new DefaultTableModel(columns, 0) {

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        trainTable = new JTable(tableModel);
        trainTable.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION);
        trainTable.setRowHeight(25);

        // Hide Train ID from the UI while retaining it in the table model.
        trainTable.removeColumn(
                trainTable.getColumnModel().getColumn(0));

        JScrollPane scrollPane = new JScrollPane(trainTable);
        mainPanel.add(scrollPane, BorderLayout.CENTER);

        // Action buttons.
        JPanel buttonPanel = new JPanel(
                new GridLayout(2, 3, 10, 10));
        buttonPanel.setBackground(Color.WHITE);

        JButton addButton = new JButton("Add Train");
        JButton updateButton = new JButton("Update Train");
        JButton deleteButton = new JButton("Delete Train");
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

        // Button actions.
        addButton.addActionListener(e -> addTrain());
        updateButton.addActionListener(e -> updateTrain());
        deleteButton.addActionListener(e -> deleteTrain());
        refreshButton.addActionListener(e -> loadTrains());
        backButton.addActionListener(e -> goBack());
    }

    // Loads all trains into the table.
    private void loadTrains() {

        try {

            List<Train> trains = trainService.getAllTrains();

            tableModel.setRowCount(0);

            for (Train train : trains) {

                tableModel.addRow(new Object[] {
                        train.getTrainId(),
                        train.getTrainNumber(),
                        train.getTrainName()
                });
            }

        } catch (SQLException e) {

            showError("Unable to load train records.", e);
        }
    }

    // Opens a form to add a train with multiple class configurations.
    private void addTrain() {

        JTextField numberField = new JTextField();
        JTextField nameField = new JTextField();

        JComboBox<String> classTypeComboBox = new JComboBox<>(VALID_CLASS_TYPES);

        JTextField seatsField = new JTextField();
        JTextField fareField = new JTextField();

        List<TrainClass> pendingClasses = new ArrayList<>();

        String[] classColumns = {
                "Class Type",
                "Total Seats",
                "Fare per KM (₹)"
        };

        DefaultTableModel classTableModel = new DefaultTableModel(classColumns, 0) {

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        JTable classTable = new JTable(classTableModel);
        classTable.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION);
        classTable.setRowHeight(24);

        JScrollPane classScrollPane = new JScrollPane(classTable);
        classScrollPane.setPreferredSize(new Dimension(580, 140));

        JPanel trainDetailsPanel = new JPanel(
                new GridLayout(2, 2, 10, 8));
        trainDetailsPanel.setBackground(Color.WHITE);

        trainDetailsPanel.add(new JLabel("Train Number:"));
        trainDetailsPanel.add(numberField);
        trainDetailsPanel.add(new JLabel("Train Name:"));
        trainDetailsPanel.add(nameField);

        JPanel classEntryPanel = new JPanel(
                new GridLayout(2, 3, 10, 8));
        classEntryPanel.setBackground(Color.WHITE);

        classEntryPanel.add(new JLabel("Class Type:"));
        classEntryPanel.add(new JLabel("Total Seats:"));
        classEntryPanel.add(new JLabel("Fare per KM (₹):"));

        classEntryPanel.add(classTypeComboBox);
        classEntryPanel.add(seatsField);
        classEntryPanel.add(fareField);

        JButton addClassButton = new JButton("Add Class");
        JButton removeClassButton = new JButton("Remove Selected Class");

        JPanel classActionPanel = new JPanel(
                new FlowLayout(FlowLayout.LEFT, 8, 5));
        classActionPanel.setBackground(Color.WHITE);

        classActionPanel.add(addClassButton);
        classActionPanel.add(removeClassButton);

        JPanel mainPanel = new JPanel(new BorderLayout(10, 12));
        mainPanel.setBorder(new EmptyBorder(15, 15, 15, 15));
        mainPanel.setBackground(Color.WHITE);

        JPanel topPanel = new JPanel(new BorderLayout(8, 12));
        topPanel.setBackground(Color.WHITE);

        JLabel trainDetailsLabel = new JLabel("TRAIN DETAILS");
        trainDetailsLabel.setFont(
                new Font("Arial", Font.BOLD, 14));

        topPanel.add(trainDetailsLabel, BorderLayout.NORTH);
        topPanel.add(trainDetailsPanel, BorderLayout.CENTER);

        JPanel classPanel = new JPanel(new BorderLayout(8, 8));
        classPanel.setBackground(Color.WHITE);

        JLabel classLabel = new JLabel("TRAIN CLASS CONFIGURATIONS");
        classLabel.setFont(
                new Font("Arial", Font.BOLD, 14));

        classPanel.add(classLabel, BorderLayout.NORTH);
        classPanel.add(classEntryPanel, BorderLayout.CENTER);
        classPanel.add(classActionPanel, BorderLayout.SOUTH);

        JPanel bottomPanel = new JPanel(new BorderLayout(5, 5));
        bottomPanel.setBackground(Color.WHITE);

        bottomPanel.add(classScrollPane, BorderLayout.CENTER);

        JLabel instructionLabel = new JLabel(
                "Add at least one class before saving the train.");
        instructionLabel.setFont(
                new Font("Arial", Font.ITALIC, 11));

        bottomPanel.add(instructionLabel, BorderLayout.SOUTH);

        JPanel contentPanel = new JPanel(new BorderLayout(10, 15));
        contentPanel.setBackground(Color.WHITE);

        contentPanel.add(topPanel, BorderLayout.NORTH);
        contentPanel.add(classPanel, BorderLayout.CENTER);
        contentPanel.add(bottomPanel, BorderLayout.SOUTH);

        mainPanel.add(contentPanel, BorderLayout.CENTER);

        JDialog dialog = new JDialog(
                this,
                "Add New Train",
                true);

        JButton saveButton = new JButton("Save Train");
        JButton cancelButton = new JButton("Cancel");

        JPanel dialogButtonPanel = new JPanel(
                new FlowLayout(FlowLayout.RIGHT));

        dialogButtonPanel.add(saveButton);
        dialogButtonPanel.add(cancelButton);

        mainPanel.add(dialogButtonPanel, BorderLayout.SOUTH);

        // Add a class configuration to the pending list and table.
        addClassButton.addActionListener(e -> {

            try {

                String classType = classTypeComboBox.getSelectedItem().toString();

                int totalSeats = Integer.parseInt(
                        seatsField.getText().trim());

                BigDecimal fare = new BigDecimal(
                        fareField.getText().trim());

                long farePerKmPaise = fare
                        .movePointRight(2)
                        .longValueExact();

                if (totalSeats <= 0) {
                    throw new IllegalArgumentException(
                            "Total seats must be greater than zero.");
                }

                if (farePerKmPaise < 0) {
                    throw new IllegalArgumentException(
                            "Fare per kilometre cannot be negative.");
                }

                // Prevent duplicate class types in the same train form.
                for (TrainClass existingClass : pendingClasses) {

                    if (existingClass.getClassType()
                            .equals(classType)) {

                        throw new IllegalArgumentException(
                                "This class type has already been added.");
                    }
                }

                pendingClasses.add(new TrainClass(
                        0,
                        classType,
                        totalSeats,
                        farePerKmPaise));

                classTableModel.addRow(new Object[] {
                        classType,
                        totalSeats,
                        BigDecimal.valueOf(
                                farePerKmPaise, 2).toPlainString()
                });

                seatsField.setText("");
                fareField.setText("");

                JOptionPane.showMessageDialog(
                        dialog,
                        "Class added successfully.",
                        "Class Added",
                        JOptionPane.INFORMATION_MESSAGE);

            } catch (NumberFormatException e1) {

                JOptionPane.showMessageDialog(
                        dialog,
                        "Enter a valid whole number for seats and a valid fare.",
                        "Invalid Class Details",
                        JOptionPane.WARNING_MESSAGE);

            } catch (ArithmeticException e1) {

                JOptionPane.showMessageDialog(
                        dialog,
                        "Fare must contain no more than two decimal places.",
                        "Invalid Fare",
                        JOptionPane.WARNING_MESSAGE);

            } catch (IllegalArgumentException e1) {

                JOptionPane.showMessageDialog(
                        dialog,
                        e1.getMessage(),
                        "Invalid Class Details",
                        JOptionPane.WARNING_MESSAGE);
            }
        });

        // Remove the selected class configuration.
        removeClassButton.addActionListener(e -> {

            int selectedRow = classTable.getSelectedRow();

            if (selectedRow == -1) {

                JOptionPane.showMessageDialog(
                        dialog,
                        "Please select a class to remove.",
                        "No Class Selected",
                        JOptionPane.WARNING_MESSAGE);

                return;
            }

            int modelRow = classTable.convertRowIndexToModel(selectedRow);

            pendingClasses.remove(modelRow);
            classTableModel.removeRow(modelRow);
        });

        // Save the complete train configuration in one transaction.
        saveButton.addActionListener(e -> {

            if (pendingClasses.isEmpty()) {

                JOptionPane.showMessageDialog(
                        dialog,
                        "Please add at least one train class.",
                        "Train Class Required",
                        JOptionPane.WARNING_MESSAGE);

                return;
            }

            try {

                boolean added = trainService.addTrainWithClasses(
                        numberField.getText(),
                        nameField.getText(),
                        pendingClasses);

                if (added) {

                    JOptionPane.showMessageDialog(
                            dialog,
                            "Train, class configurations and physical seats "
                                    + "added successfully.",
                            "Success",
                            JOptionPane.INFORMATION_MESSAGE);

                    dialog.dispose();
                    loadTrains();
                }

            } catch (IllegalArgumentException e1) {

                JOptionPane.showMessageDialog(
                        dialog,
                        e1.getMessage(),
                        "Invalid Train Details",
                        JOptionPane.WARNING_MESSAGE);

            } catch (SQLException e1) {

                showError(
                        "Unable to add the train and its class configurations. "
                                + "The transaction was rolled back.",
                        e1);
            }
        });

        cancelButton.addActionListener(e -> dialog.dispose());

        dialog.setContentPane(mainPanel);
        dialog.setDefaultCloseOperation(
                JDialog.DISPOSE_ON_CLOSE);
        dialog.setSize(680, 520);
        dialog.setResizable(false);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    // Opens a form to update the selected train.
    private void updateTrain() {

        int selectedRow = trainTable.getSelectedRow();

        if (selectedRow == -1) {

            JOptionPane.showMessageDialog(
                    this,
                    "Please select a train to update.",
                    "No Train Selected",
                    JOptionPane.WARNING_MESSAGE);

            return;
        }

        int modelRow = trainTable.convertRowIndexToModel(selectedRow);

        int trainId = (int) tableModel.getValueAt(modelRow, 0);

        JTextField numberField = new JTextField(
                tableModel.getValueAt(modelRow, 1).toString());

        JTextField nameField = new JTextField(
                tableModel.getValueAt(modelRow, 2).toString());

        Object[] fields = {
                "Train Number:", numberField,
                "Train Name:", nameField
        };

        int choice = JOptionPane.showConfirmDialog(
                this,
                fields,
                "Update Train",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);

        if (choice != JOptionPane.OK_OPTION) {
            return;
        }

        try {

            // Check whether another train already uses this number.
            if (trainService.isTrainNumberUsedByAnotherTrain(
                    numberField.getText(), trainId)) {

                JOptionPane.showMessageDialog(
                        this,
                        "Another train with this train number already exists.",
                        "Duplicate Train Number",
                        JOptionPane.WARNING_MESSAGE);

                return;
            }

            boolean updated = trainService.updateTrain(
                    trainId,
                    numberField.getText(),
                    nameField.getText());

            if (updated) {

                JOptionPane.showMessageDialog(
                        this,
                        "Train updated successfully.",
                        "Success",
                        JOptionPane.INFORMATION_MESSAGE);

                loadTrains();

            } else {

                JOptionPane.showMessageDialog(
                        this,
                        "Train record was not found.",
                        "Update Failed",
                        JOptionPane.WARNING_MESSAGE);
            }

        } catch (IllegalArgumentException e) {

            JOptionPane.showMessageDialog(
                    this,
                    e.getMessage(),
                    "Invalid Train Details",
                    JOptionPane.WARNING_MESSAGE);

        } catch (SQLException e) {

            showError(
                    "Unable to update train. Check whether the train number already exists.",
                    e);
        }
    }

    // Deletes the selected train.
    private void deleteTrain() {

        int selectedRow = trainTable.getSelectedRow();

        if (selectedRow == -1) {

            JOptionPane.showMessageDialog(
                    this,
                    "Please select a train to delete.",
                    "No Train Selected",
                    JOptionPane.WARNING_MESSAGE);

            return;
        }

        int modelRow = trainTable.convertRowIndexToModel(selectedRow);

        int trainId = (int) tableModel.getValueAt(modelRow, 0);

        String trainName = tableModel.getValueAt(modelRow, 2).toString();

        int choice = JOptionPane.showConfirmDialog(
                this,
                "Are you sure you want to delete " + trainName + "?",
                "Confirm Delete",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);

        if (choice != JOptionPane.YES_OPTION) {
            return;
        }

        try {

            boolean deleted = trainService.deleteTrain(trainId);

            if (deleted) {

                JOptionPane.showMessageDialog(
                        this,
                        "Train deleted successfully.",
                        "Success",
                        JOptionPane.INFORMATION_MESSAGE);

                loadTrains();

            } else {

                JOptionPane.showMessageDialog(
                        this,
                        "Train record was not found.",
                        "Delete Failed",
                        JOptionPane.WARNING_MESSAGE);
            }

        } catch (IllegalStateException e) {

            JOptionPane.showMessageDialog(
                    this,
                    e.getMessage(),
                    "Train Cannot Be Deleted",
                    JOptionPane.WARNING_MESSAGE);

        } catch (SQLException e) {

            showError(
                    "Unable to delete this train because of a database error.",
                    e);
        }
    }

    // Returns to the administrator dashboard.
    private void goBack() {

        AdminDashboardFrame dashboard = new AdminDashboardFrame(user);

        dashboard.setVisible(true);

        dispose();
    }

    // Displays database errors.
    private void showError(String message, SQLException e) {

        JOptionPane.showMessageDialog(
                this,
                message + "\n" + e.getMessage(),
                "Database Error",
                JOptionPane.ERROR_MESSAGE);
    }
}
