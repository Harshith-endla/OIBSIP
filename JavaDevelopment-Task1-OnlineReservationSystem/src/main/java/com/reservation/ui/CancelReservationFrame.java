
package com.reservation.ui;

import com.reservation.model.Reservation;
import com.reservation.model.User;
import com.reservation.service.ReservationService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class CancelReservationFrame extends JFrame {

    private final User user;
    private final ReservationService reservationService;

    private final DefaultTableModel tableModel;
    private final JTable reservationTable;

    private List<Reservation> activeReservations;

    public CancelReservationFrame(User user) {

        if (user == null) {
            throw new IllegalArgumentException("User cannot be null.");
        }

        this.user = user;
        this.reservationService = new ReservationService();
        this.activeReservations = new ArrayList<>();

        tableModel = new DefaultTableModel(
                new Object[] {
                        "PNR",
                        "Train Number",
                        "Train Name",
                        "Source",
                        "Destination",
                        "Journey Date",
                        "Class",
                        "Passengers",
                        "Total Fare"
                }, 0) {

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        reservationTable = new JTable(tableModel);

        initializeUI();
        loadReservations();
    }

    // Configures the cancellation screen.
    private void initializeUI() {

        setTitle("Online Reservation System - Cancel Reservation");
        setSize(1150, 600);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);
        setMinimumSize(new Dimension(900, 500));

        JPanel mainPanel = new JPanel(new BorderLayout(15, 15));
        mainPanel.setBorder(new EmptyBorder(20, 25, 20, 25));
        mainPanel.setBackground(Color.WHITE);

        JLabel titleLabel = new JLabel(
                "CANCEL RESERVATION",
                SwingConstants.CENTER);

        titleLabel.setFont(new Font("Arial", Font.BOLD, 22));

        JLabel welcomeLabel = new JLabel(
                "Active reservations booked by " + user.getFullName(),
                SwingConstants.CENTER);

        welcomeLabel.setFont(new Font("Arial", Font.PLAIN, 15));

        JPanel headingPanel = new JPanel(new GridLayout(2, 1, 5, 8));
        headingPanel.setBackground(Color.WHITE);
        headingPanel.add(titleLabel);
        headingPanel.add(welcomeLabel);

        mainPanel.add(headingPanel, BorderLayout.NORTH);

        reservationTable.setFont(new Font("Arial", Font.PLAIN, 12));
        reservationTable.setRowHeight(28);
        reservationTable.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION);

        reservationTable.getTableHeader().setFont(
                new Font("Arial", Font.BOLD, 12));

        JScrollPane scrollPane = new JScrollPane(reservationTable);
        mainPanel.add(scrollPane, BorderLayout.CENTER);

        JButton cancelButton = new JButton("Cancel Selected Reservation");
        JButton refreshButton = new JButton("Refresh");
        JButton backButton = new JButton("Back");

        JButton[] buttons = {
                cancelButton,
                refreshButton,
                backButton
        };

        JPanel buttonPanel = new JPanel(
                new FlowLayout(FlowLayout.CENTER, 15, 5));

        buttonPanel.setBackground(Color.WHITE);

        for (JButton button : buttons) {
            button.setFont(new Font("Arial", Font.BOLD, 13));
            button.setFocusPainted(false);
            buttonPanel.add(button);
        }

        mainPanel.add(buttonPanel, BorderLayout.SOUTH);

        add(mainPanel);

        cancelButton.addActionListener(e -> cancelSelectedReservation());
        refreshButton.addActionListener(e -> loadReservations());
        backButton.addActionListener(e -> dispose());
    }

    // Loads only active reservations belonging to the logged-in user.
    private void loadReservations() {

        tableModel.setRowCount(0);

        try {
            List<Reservation> reservations = reservationService.getReservationsByUserId(
                    user.getUserId());

            activeReservations = new ArrayList<>();

            for (Reservation reservation : reservations) {

                if ("BOOKED".equalsIgnoreCase(reservation.getStatus())) {
                    activeReservations.add(reservation);

                    tableModel.addRow(new Object[] {
                            reservation.getPnr(),
                            reservation.getTrainNumber(),
                            reservation.getTrainName(),
                            reservation.getSource(),
                            reservation.getDestination(),
                            reservation.getJourneyDate(),
                            reservation.getClassType(),
                            reservation.getPassengerCount(),
                            "Rs. " + reservation.getTotalFare()
                    });
                }
            }

            if (activeReservations.isEmpty()) {
                JOptionPane.showMessageDialog(
                        this,
                        "You do not have any active reservations to cancel.",
                        "No Active Reservations",
                        JOptionPane.INFORMATION_MESSAGE);
            }

        } catch (SQLException exception) {

            JOptionPane.showMessageDialog(
                    this,
                    "Unable to load your reservations: "
                            + exception.getMessage(),
                    "Database Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    // Cancels the selected reservation after user confirmation.
    private void cancelSelectedReservation() {

        int selectedRow = reservationTable.getSelectedRow();

        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(
                    this,
                    "Please select a reservation first.",
                    "No Reservation Selected",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        int modelRow = reservationTable.convertRowIndexToModel(selectedRow);

        Reservation reservation = activeReservations.get(modelRow);

        int confirmation = JOptionPane.showConfirmDialog(
                this,
                "Are you sure you want to cancel this reservation?\n\n"
                        + "PNR: " + reservation.getPnr() + "\n"
                        + "Train: " + reservation.getTrainNumber()
                        + " - " + reservation.getTrainName() + "\n"
                        + "Journey Date: " + reservation.getJourneyDate() + "\n"
                        + "Passengers: " + reservation.getPassengerCount()
                        + "\n\n"
                        + "This action cannot be undone.",
                "Confirm Reservation Cancellation",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);

        if (confirmation != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            boolean cancelled = reservationService.cancelReservation(
                    user,
                    reservation.getReservationId());

            if (cancelled) {
                JOptionPane.showMessageDialog(
                        this,
                        "Reservation cancelled successfully.\n"
                                + "PNR: " + reservation.getPnr()
                                + "\nThe seats have been restored.",
                        "Cancellation Successful",
                        JOptionPane.INFORMATION_MESSAGE);

                loadReservations();

            } else {
                JOptionPane.showMessageDialog(
                        this,
                        "This reservation could not be cancelled.\n"
                                + "It may already be cancelled or unavailable.",
                        "Cancellation Failed",
                        JOptionPane.WARNING_MESSAGE);

                loadReservations();
            }

        } catch (SQLException | IllegalArgumentException exception) {

            JOptionPane.showMessageDialog(
                    this,
                    "Unable to cancel the reservation: "
                            + exception.getMessage(),
                    "Cancellation Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }
}
