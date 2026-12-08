
package com.reservation.ui;

import com.reservation.model.Reservation;
import com.reservation.model.ReservationPassenger;
import com.reservation.model.ScheduleStop;
import com.reservation.model.TrainClass;
import com.reservation.model.TrainSchedule;
import com.reservation.model.User;
import com.reservation.service.ReservationService;
import com.reservation.service.ScheduleStopService;
import com.reservation.service.TrainClassService;
import com.reservation.service.TrainScheduleService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class BookTicketFrame extends JFrame {

        private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");

        private final User user;

        private final ReservationService reservationService;
        private final TrainScheduleService scheduleService;
        private final TrainClassService trainClassService;
        private final ScheduleStopService scheduleStopService;

        private JComboBox<TrainSchedule> scheduleComboBox;
        private JComboBox<TrainClass> classComboBox;
        private JComboBox<ScheduleStop> boardingStationComboBox;
        private JComboBox<ScheduleStop> destinationStationComboBox;

        private JSpinner passengerCountSpinner;

        private JPanel passengerPanel;

        private JLabel trainDetailsLabel;
        private JLabel fareLabel;

        private final List<JTextField> passengerNameFields = new ArrayList<>();

        private final List<JTextField> dateOfBirthFields = new ArrayList<>();

        private final List<JComboBox<String>> genderComboBoxes = new ArrayList<>();

        private final NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(
                        Locale.forLanguageTag("en-IN"));

        public BookTicketFrame(User user) {

                if (user == null) {
                        throw new IllegalArgumentException(
                                        "Logged-in user is required.");
                }

                this.user = user;

                reservationService = new ReservationService();
                scheduleService = new TrainScheduleService();
                trainClassService = new TrainClassService();
                scheduleStopService = new ScheduleStopService();

                setTitle("Online Reservation System - Book Ticket");
                setSize(1000, 750);
                setMinimumSize(new Dimension(850, 650));
                setLocationRelativeTo(null);
                setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

                initializeComponents();
                loadAvailableSchedules();
        }

        // Initializes the booking screen.
        private void initializeComponents() {

                JPanel mainPanel = new JPanel(new BorderLayout(15, 15));
                mainPanel.setBorder(
                                new EmptyBorder(20, 25, 20, 25));

                JLabel headingLabel = new JLabel("Book Train Ticket");
                headingLabel.setFont(
                                new Font("Arial", Font.BOLD, 24));

                mainPanel.add(headingLabel, BorderLayout.NORTH);

                JPanel contentPanel = new JPanel();
                contentPanel.setLayout(
                                new BoxLayout(contentPanel, BoxLayout.Y_AXIS));

                contentPanel.add(createSchedulePanel());
                contentPanel.add(Box.createVerticalStrut(15));

                contentPanel.add(createPassengerSelectionPanel());
                contentPanel.add(Box.createVerticalStrut(15));

                contentPanel.add(createPassengerPanel());

                JScrollPane scrollPane = new JScrollPane(contentPanel);
                scrollPane.setBorder(null);
                scrollPane.getVerticalScrollBar().setUnitIncrement(16);

                mainPanel.add(scrollPane, BorderLayout.CENTER);
                mainPanel.add(createButtonPanel(), BorderLayout.SOUTH);

                setContentPane(mainPanel);
        }

        // Creates the schedule, class and station selection section.
        private JPanel createSchedulePanel() {

                JPanel panel = new JPanel(new GridBagLayout());

                panel.setBorder(
                                BorderFactory.createTitledBorder(
                                                "Select Train and Journey"));

                GridBagConstraints gbc = new GridBagConstraints();

                gbc.insets = new Insets(7, 8, 7, 8);
                gbc.fill = GridBagConstraints.HORIZONTAL;

                scheduleComboBox = new JComboBox<>();

                gbc.gridx = 0;
                gbc.gridy = 0;
                gbc.weightx = 0;

                panel.add(new JLabel("Train Schedule:"), gbc);

                gbc.gridx = 1;
                gbc.weightx = 1;

                panel.add(scheduleComboBox, gbc);

                JButton refreshButton = new JButton("Refresh");

                refreshButton.addActionListener(
                                event -> loadAvailableSchedules());

                gbc.gridx = 2;
                gbc.weightx = 0;

                panel.add(refreshButton, gbc);

                trainDetailsLabel = new JLabel(
                                "Select a schedule to view train details.");

                gbc.gridx = 0;
                gbc.gridy = 1;
                gbc.gridwidth = 3;

                panel.add(trainDetailsLabel, gbc);

                gbc.gridwidth = 1;

                classComboBox = new JComboBox<>();

                gbc.gridx = 0;
                gbc.gridy = 2;

                panel.add(new JLabel("Train Class:"), gbc);

                gbc.gridx = 1;
                gbc.gridwidth = 2;

                panel.add(classComboBox, gbc);

                gbc.gridwidth = 1;

                boardingStationComboBox = new JComboBox<>();

                gbc.gridx = 0;
                gbc.gridy = 3;

                panel.add(new JLabel("Boarding Station:"), gbc);

                gbc.gridx = 1;
                gbc.gridwidth = 2;

                panel.add(boardingStationComboBox, gbc);

                gbc.gridwidth = 1;

                destinationStationComboBox = new JComboBox<>();

                gbc.gridx = 0;
                gbc.gridy = 4;

                panel.add(new JLabel("Destination Station:"), gbc);

                gbc.gridx = 1;
                gbc.gridwidth = 2;

                panel.add(destinationStationComboBox, gbc);

                fareLabel = new JLabel(
                                "Select a train class to view its fare per kilometre.");

                gbc.gridx = 0;
                gbc.gridy = 5;
                gbc.gridwidth = 3;

                panel.add(fareLabel, gbc);

                scheduleComboBox.addActionListener(
                                event -> loadSelectedScheduleDetails());

                boardingStationComboBox.addActionListener(
                                event -> updateDestinationStations());

                classComboBox.addActionListener(
                                event -> updateFareInformation());

                return panel;
        }

        // Creates the passenger count selection section.
        private JPanel createPassengerSelectionPanel() {

                JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT));

                panel.setBorder(
                                BorderFactory.createTitledBorder(
                                                "Passenger Selection"));

                panel.add(new JLabel("Number of Passengers:"));

                passengerCountSpinner = new JSpinner(
                                new SpinnerNumberModel(1, 1, 7, 1));

                passengerCountSpinner.addChangeListener(
                                event -> updatePassengerFields());

                panel.add(passengerCountSpinner);

                return panel;
        }

        // Creates the passenger details section.
        private JPanel createPassengerPanel() {

                passengerPanel = new JPanel(new GridBagLayout());

                passengerPanel.setBorder(
                                BorderFactory.createTitledBorder(
                                                "Passenger Details"));

                updatePassengerFields();

                return passengerPanel;
        }

        // Creates the bottom action buttons.
        private JPanel createButtonPanel() {

                JPanel panel = new JPanel(
                                new FlowLayout(FlowLayout.RIGHT));

                JButton confirmButton = new JButton("Confirm Booking");
                JButton closeButton = new JButton("Close");

                confirmButton.addActionListener(
                                event -> confirmBooking());

                closeButton.addActionListener(
                                event -> dispose());

                panel.add(confirmButton);
                panel.add(closeButton);

                return panel;
        }

        // Loads schedules available for booking.
        private void loadAvailableSchedules() {

                try {
                        scheduleComboBox.removeAllItems();

                        List<TrainSchedule> schedules = scheduleService.getAvailableSchedulesForBooking();

                        for (TrainSchedule schedule : schedules) {
                                scheduleComboBox.addItem(schedule);
                        }

                        if (schedules.isEmpty()) {
                                trainDetailsLabel.setText(
                                                "No available train schedules found.");
                        }

                        loadSelectedScheduleDetails();

                } catch (SQLException exception) {

                        JOptionPane.showMessageDialog(
                                        this,
                                        "Unable to load train schedules.\n"
                                                        + exception.getMessage(),
                                        "Schedule Error",
                                        JOptionPane.ERROR_MESSAGE);
                }
        }

        // Loads classes and stops for the selected schedule.
        private void loadSelectedScheduleDetails() {

                TrainSchedule schedule = (TrainSchedule) scheduleComboBox.getSelectedItem();

                classComboBox.removeAllItems();
                boardingStationComboBox.removeAllItems();
                destinationStationComboBox.removeAllItems();

                if (schedule == null) {
                        trainDetailsLabel.setText(
                                        "Select a schedule to view train details.");

                        updateFareInformation();
                        return;
                }

                try {
                        trainDetailsLabel.setText(
                                        "Train: " + schedule.getTrainNumber()
                                                        + " - " + schedule.getTrainName()
                                                        + " | Direction: " + schedule.getDirection()
                                                        + " | Service Date: " + schedule.getServiceDate()
                                                        + " | Departure: " + schedule.getDepartureDateTime());

                        List<TrainClass> classes = trainClassService.getTrainClassesByTrainId(
                                        schedule.getTrainId());

                        for (TrainClass trainClass : classes) {
                                classComboBox.addItem(trainClass);
                        }

                        List<ScheduleStop> stops = scheduleStopService.getStopsByScheduleId(
                                        schedule.getScheduleId());

                        for (ScheduleStop stop : stops) {
                                boardingStationComboBox.addItem(stop);
                        }

                        updateDestinationStations();
                        updateFareInformation();

                        if (classes.isEmpty()) {
                                fareLabel.setText(
                                                "No train classes are configured for this train.");
                        }

                        if (stops.size() < 2) {
                                trainDetailsLabel.setText(
                                                trainDetailsLabel.getText()
                                                                + " | Schedule stops are incomplete.");
                        }

                } catch (SQLException exception) {

                        JOptionPane.showMessageDialog(
                                        this,
                                        "Unable to load schedule details.\n"
                                                        + exception.getMessage(),
                                        "Schedule Error",
                                        JOptionPane.ERROR_MESSAGE);
                }
        }

        // Only allows destinations after the selected boarding station.
        private void updateDestinationStations() {

                ScheduleStop boardingStop = (ScheduleStop) boardingStationComboBox.getSelectedItem();

                ScheduleStop previousDestination = (ScheduleStop) destinationStationComboBox.getSelectedItem();

                destinationStationComboBox.removeAllItems();

                TrainSchedule schedule = (TrainSchedule) scheduleComboBox.getSelectedItem();

                if (boardingStop == null || schedule == null) {
                        return;
                }

                try {
                        List<ScheduleStop> stops = scheduleStopService.getStopsByScheduleId(
                                        schedule.getScheduleId());

                        int previousDestinationId = previousDestination == null
                                        ? -1
                                        : previousDestination.getStationId();

                        int firstAvailableDestinationId = -1;

                        for (ScheduleStop stop : stops) {

                                if (stop.getStopSequence() > boardingStop.getStopSequence()) {

                                        destinationStationComboBox.addItem(stop);

                                        if (firstAvailableDestinationId == -1) {
                                                firstAvailableDestinationId = stop.getStationId();
                                        }
                                }
                        }

                        if (previousDestinationId != -1) {

                                for (int i = 0; i < destinationStationComboBox.getItemCount(); i++) {

                                        ScheduleStop stop = destinationStationComboBox.getItemAt(i);

                                        if (stop.getStationId() == previousDestinationId) {
                                                destinationStationComboBox.setSelectedIndex(i);
                                                return;
                                        }
                                }
                        }

                        if (firstAvailableDestinationId != -1) {
                                destinationStationComboBox.setSelectedIndex(0);
                        }

                } catch (SQLException exception) {

                        JOptionPane.showMessageDialog(
                                        this,
                                        "Unable to load destination stations.\n"
                                                        + exception.getMessage(),
                                        "Station Error",
                                        JOptionPane.ERROR_MESSAGE);
                }
        }

        // Displays the selected class's per-kilometre fare.
        private void updateFareInformation() {

                TrainClass trainClass = (TrainClass) classComboBox.getSelectedItem();

                if (trainClass == null) {
                        fareLabel.setText(
                                        "Select a train class to view its fare per kilometre.");
                        return;
                }

                BigDecimal farePerKm = BigDecimal.valueOf(
                                trainClass.getFarePerKmPaise(), 2);

                fareLabel.setText(
                                "Class: " + trainClass.getClassType()
                                                + " | Total configured seats: "
                                                + trainClass.getTotalSeats()
                                                + " | Fare per km: "
                                                + currencyFormat.format(farePerKm));
        }

        // Dynamically creates passenger input fields.
        private void updatePassengerFields() {

                if (passengerPanel == null) {
                        return;
                }

                passengerPanel.removeAll();

                passengerNameFields.clear();
                dateOfBirthFields.clear();
                genderComboBoxes.clear();

                GridBagConstraints gbc = new GridBagConstraints();

                gbc.insets = new Insets(6, 8, 6, 8);
                gbc.fill = GridBagConstraints.HORIZONTAL;

                gbc.weightx = 1;

                String[] headings = {
                                "Passenger",
                                "Full Name",
                                "Date of Birth (yyyy-MM-dd)",
                                "Gender"
                };

                for (int column = 0; column < headings.length; column++) {

                        gbc.gridx = column;
                        gbc.gridy = 0;

                        JLabel label = new JLabel(headings[column]);
                        label.setFont(
                                        new Font("Arial", Font.BOLD, 12));

                        passengerPanel.add(label, gbc);
                }

                int passengerCount = (Integer) passengerCountSpinner.getValue();

                for (int i = 0; i < passengerCount; i++) {

                        gbc.gridy = i + 1;

                        gbc.gridx = 0;
                        passengerPanel.add(
                                        new JLabel("Passenger " + (i + 1)), gbc);

                        JTextField nameField = new JTextField(15);

                        gbc.gridx = 1;
                        passengerPanel.add(nameField, gbc);

                        passengerNameFields.add(nameField);

                        JTextField dobField = new JTextField(12);

                        gbc.gridx = 2;
                        passengerPanel.add(dobField, gbc);

                        dateOfBirthFields.add(dobField);

                        JComboBox<String> genderComboBox = new JComboBox<>(
                                        new String[] {
                                                        "Select Gender",
                                                        "MALE",
                                                        "FEMALE",
                                                        "OTHER"
                                        });

                        gbc.gridx = 3;
                        passengerPanel.add(genderComboBox, gbc);

                        genderComboBoxes.add(genderComboBox);
                }

                passengerPanel.revalidate();
                passengerPanel.repaint();
        }

        // Collects passenger details from the input fields.
        private List<ReservationPassenger> collectPassengers(
                        int scheduleId,
                        int trainClassId) {

                List<ReservationPassenger> passengers = new ArrayList<>();

                for (int i = 0; i < passengerNameFields.size(); i++) {

                        String name = passengerNameFields.get(i).getText().trim();

                        String dateOfBirth = dateOfBirthFields.get(i).getText().trim();

                        String gender = (String) genderComboBoxes.get(i).getSelectedItem();

                        if (name.isEmpty()
                                        || dateOfBirth.isEmpty()
                                        || gender == null
                                        || gender.equals("Select Gender")) {

                                throw new IllegalArgumentException(
                                                "Please complete all details for passenger "
                                                                + (i + 1) + ".");
                        }

                        passengers.add(
                                        new ReservationPassenger(
                                                        0,
                                                        0,
                                                        scheduleId,
                                                        trainClassId,
                                                        name,
                                                        dateOfBirth,
                                                        gender,
                                                        null));
                }

                return passengers;
        }

        // Formats a schedule stop's date and time.
        private String formatStopDateTime(
                        LocalDateTime dateTime) {

                if (dateTime == null) {
                        return "Not available";
                }

                return dateTime.format(TIME_FORMATTER);
        }

        // Confirms and submits the booking.
        private void confirmBooking() {

                TrainSchedule schedule = (TrainSchedule) scheduleComboBox.getSelectedItem();

                TrainClass trainClass = (TrainClass) classComboBox.getSelectedItem();

                ScheduleStop boardingStop = (ScheduleStop) boardingStationComboBox.getSelectedItem();

                ScheduleStop destinationStop = (ScheduleStop) destinationStationComboBox.getSelectedItem();

                if (schedule == null
                                || trainClass == null
                                || boardingStop == null
                                || destinationStop == null) {

                        JOptionPane.showMessageDialog(
                                        this,
                                        "Please select a train schedule, class, "
                                                        + "boarding station and destination station.",
                                        "Selection Required",
                                        JOptionPane.WARNING_MESSAGE);

                        return;
                }

                try {
                        List<ReservationPassenger> passengers = collectPassengers(
                                        schedule.getScheduleId(),
                                        trainClass.getTrainClassId());

                        int confirmation = JOptionPane.showConfirmDialog(
                                        this,
                                        "Train: " + schedule.getTrainName()
                                                        + "\nTrain Number: " + schedule.getTrainNumber()
                                                        + "\nClass: " + trainClass.getClassType()
                                                        + "\nBoarding Station: "
                                                        + boardingStop.getStationName()
                                                        + "\nDestination Station: "
                                                        + destinationStop.getStationName()
                                                        + "\nJourney Date: " + schedule.getServiceDate()
                                                        + "\nDeparture: "
                                                        + formatStopDateTime(
                                                                        boardingStop.getDepartureDatetime())
                                                        + "\nArrival: "
                                                        + formatStopDateTime(
                                                                        destinationStop.getArrivalDatetime())
                                                        + "\nPassengers: " + passengers.size()
                                                        + "\n\nThe final fare will be calculated "
                                                        + "using the selected route distance and class."
                                                        + "\n\nConfirm your booking?",
                                        "Confirm Reservation",
                                        JOptionPane.YES_NO_OPTION);

                        if (confirmation != JOptionPane.YES_OPTION) {
                                return;
                        }

                        Reservation reservation = reservationService.createReservation(
                                        user,
                                        schedule.getScheduleId(),
                                        trainClass.getTrainClassId(),
                                        boardingStop.getStationId(),
                                        destinationStop.getStationId(),
                                        passengers);

                        JOptionPane.showMessageDialog(
                                        this,
                                        "Ticket booked successfully!"
                                                        + "\n\nPNR: " + reservation.getPnr()
                                                        + "\nTrain: " + reservation.getTrainName()
                                                        + "\nTrain Number: " + reservation.getTrainNumber()
                                                        + "\nClass: " + reservation.getClassType()
                                                        + "\nFrom: " + reservation.getSource()
                                                        + "\nTo: " + reservation.getDestination()
                                                        + "\nJourney Date: "
                                                        + reservation.getJourneyDate()
                                                        + "\nDeparture: "
                                                        + reservation.getDepartureTime()
                                                        + "\nArrival: "
                                                        + reservation.getArrivalTime()
                                                        + "\nPassengers: "
                                                        + reservation.getPassengerCount()
                                                        + "\nTotal Fare: "
                                                        + currencyFormat.format(
                                                                        reservation.getTotalFare()),
                                        "Booking Successful",
                                        JOptionPane.INFORMATION_MESSAGE);

                        loadAvailableSchedules();

                        passengerCountSpinner.setValue(1);
                        updatePassengerFields();

                } catch (IllegalArgumentException exception) {

                        JOptionPane.showMessageDialog(
                                        this,
                                        exception.getMessage(),
                                        "Invalid Booking Details",
                                        JOptionPane.WARNING_MESSAGE);

                } catch (SQLException exception) {

                        JOptionPane.showMessageDialog(
                                        this,
                                        "Unable to complete the booking.\n"
                                                        + exception.getMessage(),
                                        "Booking Error",
                                        JOptionPane.ERROR_MESSAGE);
                }
        }
}
