
package com.reservation.ui;

import com.reservation.constants.UserRole;
import com.reservation.model.Train;
import com.reservation.model.TrainClass;
import com.reservation.model.User;
import com.reservation.service.TrainClassService;
import com.reservation.service.TrainService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

public class ManageTrainClassesFrame extends JFrame {

    private static final String[] SUPPORTED_CLASS_TYPES = {
            "1A", "2A", "3A", "3E",
            "SL", "CC", "EC", "2S",
            "FC", "EA", "EV", "VS"
    };

    private final User user;
    private final TrainClassService trainClassService;
    private final TrainService trainService;

    private JComboBox<Train> trainComboBox;
    private JTable classTable;
    private DefaultTableModel tableModel;

    public ManageTrainClassesFrame(User user) {

        if (user == null || !UserRole.ADMIN.equals(user.getRole())) {
            throw new IllegalArgumentException(
                    "Only administrators can manage train classes.");
        }

        this.user = user;
        this.trainClassService = new TrainClassService();
        this.trainService = new TrainService();

        initializeUI();
        loadTrains();
    }

    // Configure the train class management window.
    private void initializeUI() {

        setTitle("Online Reservation System - Manage Train Classes");
        setSize(1000, 600);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);

        JPanel mainPanel = new JPanel(new BorderLayout(15, 15));
        mainPanel.setBorder(new EmptyBorder(20, 25, 20, 25));
        mainPanel.setBackground(Color.WHITE);

        JLabel titleLabel = new JLabel(
                "MANAGE TRAIN CLASSES",
                SwingConstants.CENTER);

        titleLabel.setFont(new Font("Arial", Font.BOLD, 22));

        mainPanel.add(titleLabel, BorderLayout.NORTH);

        JPanel selectionPanel = new JPanel(
                new FlowLayout(FlowLayout.LEFT, 10, 10));

        selectionPanel.setBackground(Color.WHITE);

        selectionPanel.add(new JLabel("Select Train:"));

        trainComboBox = new JComboBox<>();
        trainComboBox.setPreferredSize(new Dimension(350, 30));

        selectionPanel.add(trainComboBox);

        String[] columns = {
                "Class ID",
                "Class Type",
                "Total Seats",
                "Fare Per KM (₹)"
        };

        tableModel = new DefaultTableModel(columns, 0) {

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        classTable = new JTable(tableModel);
        classTable.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION);
        classTable.setRowHeight(25);

        JPanel centerPanel = new JPanel(new BorderLayout(10, 10));
        centerPanel.setBackground(Color.WHITE);

        centerPanel.add(selectionPanel, BorderLayout.NORTH);
        centerPanel.add(new JScrollPane(classTable), BorderLayout.CENTER);

        mainPanel.add(centerPanel, BorderLayout.CENTER);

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

        trainComboBox.addActionListener(e -> loadTrainClasses());

        addButton.addActionListener(e -> addClass());
        updateButton.addActionListener(e -> updateClass());
        deleteButton.addActionListener(e -> deleteClass());
        refreshButton.addActionListener(e -> refreshData());
        backButton.addActionListener(e -> goBack());
    }

    // Load all trains into the dropdown.
    private void loadTrains() {

        try {

            List<Train> trains = trainService.getAllTrains();

            trainComboBox.removeAllItems();

            for (Train train : trains) {
                trainComboBox.addItem(train);
            }

            if (trains.isEmpty()) {

                tableModel.setRowCount(0);

                showWarning(
                        "No trains found. Please add a train first.");

                return;
            }

            loadTrainClasses();

        } catch (SQLException e) {

            showError("Unable to load trains.", e);
        }
    }

    // Load class configurations for the selected train.
    private void loadTrainClasses() {

        Train selectedTrain = (Train) trainComboBox.getSelectedItem();

        tableModel.setRowCount(0);

        if (selectedTrain == null) {
            return;
        }

        try {

            List<TrainClass> trainClasses = trainClassService.getTrainClassesByTrainId(
                    selectedTrain.getTrainId());

            for (TrainClass trainClass : trainClasses) {

                tableModel.addRow(new Object[] {
                        trainClass.getTrainClassId(),
                        trainClass.getClassType(),
                        trainClass.getTotalSeats(),
                        BigDecimal.valueOf(
                                trainClass.getFarePerKmPaise(), 2)
                });
            }

        } catch (SQLException e) {

            showError("Unable to load train classes.", e);

        } catch (IllegalArgumentException e) {

            showWarning(e.getMessage());
        }
    }

    // Add a class configuration to the selected train.
    private void addClass() {

        Train selectedTrain = (Train) trainComboBox.getSelectedItem();

        if (selectedTrain == null) {
            showWarning("Please select a train first.");
            return;
        }

        JComboBox<String> classTypeComboBox = new JComboBox<>(SUPPORTED_CLASS_TYPES);

        JTextField totalSeatsField = new JTextField();
        JTextField farePerKmField = new JTextField();

        JPanel formPanel = createClassForm(
                classTypeComboBox,
                totalSeatsField,
                farePerKmField);

        int choice = JOptionPane.showConfirmDialog(
                this,
                formPanel,
                "Add Train Class",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);

        if (choice != JOptionPane.OK_OPTION) {
            return;
        }

        try {

            int totalSeats = Integer.parseInt(
                    totalSeatsField.getText().trim());

            long farePerKmPaise = parseFareToPaise(
                    farePerKmField.getText());

            String classType = (String) classTypeComboBox.getSelectedItem();

            boolean added = trainClassService.addTrainClass(
                    selectedTrain.getTrainId(),
                    classType,
                    totalSeats,
                    farePerKmPaise);

            if (added) {

                JOptionPane.showMessageDialog(
                        this,
                        "Train class added successfully.",
                        "Success",
                        JOptionPane.INFORMATION_MESSAGE);

                loadTrainClasses();

            } else {

                showWarning("Train class could not be added.");
            }

        } catch (NumberFormatException | ArithmeticException e) {

            showWarning(
                    "Enter a valid whole number of seats and a fare "
                            + "with no more than two decimal places.");

        } catch (IllegalArgumentException e) {

            showWarning(e.getMessage());

        } catch (SQLException e) {

            showError("Unable to add train class.", e);
        }
    }

    // Update the selected train class.
    private void updateClass() {

        int selectedRow = classTable.getSelectedRow();

        if (selectedRow == -1) {
            showWarning("Please select a class to update.");
            return;
        }

        int trainClassId = (int) tableModel.getValueAt(selectedRow, 0);

        try {

            TrainClass existingClass = trainClassService.getTrainClassById(trainClassId);

            if (existingClass == null) {
                showWarning("Selected train class was not found.");
                loadTrainClasses();
                return;
            }

            JComboBox<Train> editTrainComboBox = createTrainComboBox();

            if (editTrainComboBox == null) {
                return;
            }

            selectTrain(
                    editTrainComboBox,
                    existingClass.getTrainId());

            JComboBox<String> classTypeComboBox = new JComboBox<>(SUPPORTED_CLASS_TYPES);

            classTypeComboBox.setSelectedItem(
                    existingClass.getClassType());

            JTextField totalSeatsField = new JTextField(
                    String.valueOf(existingClass.getTotalSeats()));

            JTextField farePerKmField = new JTextField(
                    BigDecimal.valueOf(
                            existingClass.getFarePerKmPaise(), 2)
                            .toPlainString());

            JPanel formPanel = new JPanel(
                    new GridLayout(0, 2, 10, 10));

            formPanel.add(new JLabel("Select Train:"));
            formPanel.add(editTrainComboBox);

            formPanel.add(new JLabel("Class Type:"));
            formPanel.add(classTypeComboBox);

            formPanel.add(new JLabel("Total Seats:"));
            formPanel.add(totalSeatsField);

            formPanel.add(new JLabel("Fare Per KM (₹):"));
            formPanel.add(farePerKmField);

            int choice = JOptionPane.showConfirmDialog(
                    this,
                    formPanel,
                    "Update Train Class",
                    JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.PLAIN_MESSAGE);

            if (choice != JOptionPane.OK_OPTION) {
                return;
            }

            Train selectedTrain = (Train) editTrainComboBox.getSelectedItem();

            if (selectedTrain == null) {
                showWarning("Please select a train.");
                return;
            }

            int totalSeats = Integer.parseInt(
                    totalSeatsField.getText().trim());

            long farePerKmPaise = parseFareToPaise(
                    farePerKmField.getText());

            String classType = (String) classTypeComboBox.getSelectedItem();

            boolean updated = trainClassService.updateTrainClass(
                    trainClassId,
                    selectedTrain.getTrainId(),
                    classType,
                    totalSeats,
                    farePerKmPaise);

            if (updated) {

                JOptionPane.showMessageDialog(
                        this,
                        "Train class updated successfully.",
                        "Success",
                        JOptionPane.INFORMATION_MESSAGE);

                loadTrainClasses();

            } else {

                showWarning("Train class could not be updated.");
            }

        } catch (NumberFormatException | ArithmeticException e) {

            showWarning(
                    "Enter a valid whole number of seats and a fare "
                            + "with no more than two decimal places.");

        } catch (IllegalArgumentException e) {

            showWarning(e.getMessage());

        } catch (SQLException e) {

            showError("Unable to update train class.", e);
        }
    }

    // Delete the selected train class.
    private void deleteClass() {

        int selectedRow = classTable.getSelectedRow();

        if (selectedRow == -1) {
            showWarning("Please select a class to delete.");
            return;
        }

        int trainClassId = (int) tableModel.getValueAt(selectedRow, 0);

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

            boolean deleted = trainClassService.deleteTrainClass(trainClassId);

            if (deleted) {

                JOptionPane.showMessageDialog(
                        this,
                        "Train class deleted successfully.",
                        "Success",
                        JOptionPane.INFORMATION_MESSAGE);

                loadTrainClasses();

            } else {

                showWarning("Train class could not be deleted.");
            }

        } catch (IllegalArgumentException e) {

            showWarning(e.getMessage());

        } catch (SQLException e) {

            showError(
                    "Unable to delete train class. It may have "
                            + "associated schedules, seats or reservations.",
                    e);
        }
    }

    // Create a dropdown containing all trains.
    private JComboBox<Train> createTrainComboBox()
            throws SQLException {

        List<Train> trains = trainService.getAllTrains();

        if (trains.isEmpty()) {
            showWarning("No trains are available.");
            return null;
        }

        JComboBox<Train> comboBox = new JComboBox<>();

        for (Train train : trains) {
            comboBox.addItem(train);
        }

        return comboBox;
    }

    // Select a train by its ID.
    private void selectTrain(
            JComboBox<Train> comboBox,
            int trainId) {

        for (int i = 0; i < comboBox.getItemCount(); i++) {

            Train train = comboBox.getItemAt(i);

            if (train.getTrainId() == trainId) {
                comboBox.setSelectedIndex(i);
                return;
            }
        }
    }

    // Convert rupees into integer paise.
    private long parseFareToPaise(String fareText) {

        if (fareText == null || fareText.isBlank()) {
            throw new IllegalArgumentException(
                    "Fare per kilometre is required.");
        }

        try {

            return new BigDecimal(fareText.trim())
                    .movePointRight(2)
                    .longValueExact();

        } catch (NumberFormatException | ArithmeticException e) {

            throw new IllegalArgumentException(
                    "Enter a valid fare with no more than two decimal places.");
        }
    }

    // Create the add-class form.
    private JPanel createClassForm(
            JComboBox<String> classTypeComboBox,
            JTextField totalSeatsField,
            JTextField farePerKmField) {

        JPanel formPanel = new JPanel(
                new GridLayout(0, 2, 10, 10));

        formPanel.add(new JLabel("Class Type:"));
        formPanel.add(classTypeComboBox);

        formPanel.add(new JLabel("Total Seats:"));
        formPanel.add(totalSeatsField);

        formPanel.add(new JLabel("Fare Per KM (₹):"));
        formPanel.add(farePerKmField);

        return formPanel;
    }

    // Refresh train and class information.
    private void refreshData() {
        loadTrains();
    }

    // Return to the administrator dashboard.
    private void goBack() {

        AdminDashboardFrame dashboard = new AdminDashboardFrame(user);

        dashboard.setVisible(true);
        dispose();
    }

    // Display warning messages.
    private void showWarning(String message) {

        JOptionPane.showMessageDialog(
                this,
                message,
                "Invalid Details",
                JOptionPane.WARNING_MESSAGE);
    }

    // Display database errors.
    private void showError(String message, SQLException e) {

        JOptionPane.showMessageDialog(
                this,
                message + "\n" + e.getMessage(),
                "Database Error",
                JOptionPane.ERROR_MESSAGE);
    }
}
