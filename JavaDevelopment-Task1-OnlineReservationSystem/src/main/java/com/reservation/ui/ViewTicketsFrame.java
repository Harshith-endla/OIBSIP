
package com.reservation.ui;

import com.reservation.model.Reservation;
import com.reservation.model.ReservationPassenger;
import com.reservation.model.User;
import com.reservation.service.ReservationService;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.IOException;
import java.sql.SQLException;
import java.util.List;

public class ViewTicketsFrame extends JFrame {

    private final User user;
    private final ReservationService reservationService;

    private final DefaultTableModel tableModel;
    private final JTable ticketTable;

    private List<Reservation> reservations;

    public ViewTicketsFrame(User user) {

        if (user == null) {
            throw new IllegalArgumentException("User cannot be null.");
        }

        this.user = user;
        this.reservationService = new ReservationService();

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
                        "Total Fare",
                        "Status"
                }, 0) {

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        ticketTable = new JTable(tableModel);

        initializeUI();
        loadReservations();
    }

    // Configures the ticket screen.
    private void initializeUI() {

        setTitle("Online Reservation System - Digital Tickets");
        setSize(1150, 600);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);
        setMinimumSize(new Dimension(900, 500));

        JPanel mainPanel = new JPanel(new BorderLayout(15, 15));
        mainPanel.setBorder(new EmptyBorder(20, 25, 20, 25));
        mainPanel.setBackground(Color.WHITE);

        JLabel titleLabel = new JLabel(
                "MY DIGITAL TICKETS",
                SwingConstants.CENTER);

        titleLabel.setFont(new Font("Arial", Font.BOLD, 22));

        JLabel welcomeLabel = new JLabel(
                "Reservations booked by " + user.getFullName(),
                SwingConstants.CENTER);

        welcomeLabel.setFont(new Font("Arial", Font.PLAIN, 15));

        JPanel headingPanel = new JPanel(new GridLayout(2, 1, 5, 8));
        headingPanel.setBackground(Color.WHITE);
        headingPanel.add(titleLabel);
        headingPanel.add(welcomeLabel);

        mainPanel.add(headingPanel, BorderLayout.NORTH);

        ticketTable.setFont(new Font("Arial", Font.PLAIN, 12));
        ticketTable.setRowHeight(28);
        ticketTable.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION);

        ticketTable.getTableHeader().setFont(
                new Font("Arial", Font.BOLD, 12));

        JScrollPane scrollPane = new JScrollPane(ticketTable);
        mainPanel.add(scrollPane, BorderLayout.CENTER);

        JButton viewButton = new JButton("View Ticket");
        JButton downloadButton = new JButton("Download PDF");
        JButton refreshButton = new JButton("Refresh");
        JButton backButton = new JButton("Back");

        JButton[] buttons = {
                viewButton,
                downloadButton,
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

        viewButton.addActionListener(e -> viewSelectedTicket());

        downloadButton.addActionListener(e -> downloadSelectedTicket());

        refreshButton.addActionListener(e -> loadReservations());

        backButton.addActionListener(e -> dispose());
    }

    // Loads reservations belonging to the logged-in user.
    private void loadReservations() {

        tableModel.setRowCount(0);

        try {
            reservations = reservationService.getReservationsByUserId(
                    user.getUserId());

            if (reservations.isEmpty()) {
                JOptionPane.showMessageDialog(
                        this,
                        "You have not booked any tickets yet.",
                        "No Reservations",
                        JOptionPane.INFORMATION_MESSAGE);

                return;
            }

            for (Reservation reservation : reservations) {

                tableModel.addRow(new Object[] {
                        reservation.getPnr(),
                        reservation.getTrainNumber(),
                        reservation.getTrainName(),
                        reservation.getSource(),
                        reservation.getDestination(),
                        reservation.getJourneyDate(),
                        reservation.getClassType(),
                        reservation.getPassengerCount(),
                        "Rs. " + reservation.getTotalFare(),
                        reservation.getStatus()
                });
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

    // Returns the currently selected reservation.
    private Reservation getSelectedReservation() {

        int selectedRow = ticketTable.getSelectedRow();

        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(
                    this,
                    "Please select a reservation first.",
                    "No Reservation Selected",
                    JOptionPane.WARNING_MESSAGE);

            return null;
        }

        return reservations.get(
                ticketTable.convertRowIndexToModel(selectedRow));
    }

    // Displays the selected ticket and passenger details.
    private void viewSelectedTicket() {

        Reservation reservation = getSelectedReservation();

        if (reservation == null) {
            return;
        }

        try {
            List<ReservationPassenger> passengers = reservationService.getPassengersByReservationId(
                    reservation.getReservationId());

            StringBuilder ticketDetails = new StringBuilder();

            ticketDetails.append("DIGITAL TRAIN TICKET\n");
            ticketDetails.append("----------------------------------------\n");
            ticketDetails.append("PNR: ").append(reservation.getPnr()).append("\n");
            ticketDetails.append("Train Number: ")
                    .append(reservation.getTrainNumber()).append("\n");
            ticketDetails.append("Train Name: ")
                    .append(reservation.getTrainName()).append("\n");
            ticketDetails.append("Route: ")
                    .append(reservation.getSource())
                    .append(" -> ")
                    .append(reservation.getDestination()).append("\n");
            ticketDetails.append("Journey Date: ")
                    .append(reservation.getJourneyDate()).append("\n");
            ticketDetails.append("Departure: ")
                    .append(reservation.getDepartureTime()).append("\n");
            ticketDetails.append("Arrival: ")
                    .append(reservation.getArrivalTime()).append("\n");
            ticketDetails.append("Class: ")
                    .append(reservation.getClassType()).append("\n");
            ticketDetails.append("Booking Date: ")
                    .append(reservation.getBookingDate()).append("\n");
            ticketDetails.append("Passenger Count: ")
                    .append(reservation.getPassengerCount()).append("\n");
            ticketDetails.append("Total Fare: Rs. ")
                    .append(reservation.getTotalFare()).append("\n");
            ticketDetails.append("Status: ")
                    .append(reservation.getStatus()).append("\n");

            ticketDetails.append("\nPASSENGER DETAILS\n");
            ticketDetails.append("----------------------------------------\n");

            for (int i = 0; i < passengers.size(); i++) {

                ReservationPassenger passenger = passengers.get(i);

                ticketDetails.append("Passenger ")
                        .append(i + 1).append("\n");

                ticketDetails.append("Name: ")
                        .append(passenger.getPassengerName()).append("\n");

                ticketDetails.append("Date of Birth: ")
                        .append(passenger.getDateOfBirth()).append("\n");

                ticketDetails.append("Gender: ")
                        .append(passenger.getGender()).append("\n");

                ticketDetails.append("Seat Number: ")
                        .append(passenger.getSeatNumber() == null
                                ? "Not Assigned"
                                : passenger.getSeatNumber())
                        .append("\n\n");
            }

            JTextArea textArea = new JTextArea(
                    ticketDetails.toString());

            textArea.setFont(new Font("Monospaced", Font.PLAIN, 13));
            textArea.setEditable(false);
            textArea.setCaretPosition(0);
            textArea.setMargin(new Insets(15, 15, 15, 15));

            JScrollPane scrollPane = new JScrollPane(textArea);
            scrollPane.setPreferredSize(new Dimension(550, 500));

            JOptionPane.showMessageDialog(
                    this,
                    scrollPane,
                    "Digital Ticket - " + reservation.getPnr(),
                    JOptionPane.INFORMATION_MESSAGE);

        } catch (SQLException exception) {

            JOptionPane.showMessageDialog(
                    this,
                    "Unable to retrieve passenger details: "
                            + exception.getMessage(),
                    "Database Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    // Generates and saves the selected ticket as a PDF.
    private void downloadSelectedTicket() {

        Reservation reservation = getSelectedReservation();

        if (reservation == null) {
            return;
        }

        try {
            List<ReservationPassenger> passengers = reservationService.getPassengersByReservationId(
                    reservation.getReservationId());

            JFileChooser fileChooser = new JFileChooser();

            fileChooser.setDialogTitle("Save Digital Ticket");

            fileChooser.setSelectedFile(
                    new java.io.File(
                            "Ticket_" + reservation.getPnr() + ".pdf"));

            int choice = fileChooser.showSaveDialog(this);

            if (choice != JFileChooser.APPROVE_OPTION) {
                return;
            }

            java.io.File file = fileChooser.getSelectedFile();

            if (!file.getName().toLowerCase().endsWith(".pdf")) {
                file = new java.io.File(file.getAbsolutePath() + ".pdf");
            }

            if (file.exists()) {

                int overwriteChoice = JOptionPane.showConfirmDialog(
                        this,
                        "This file already exists. Do you want to replace it?",
                        "Confirm Overwrite",
                        JOptionPane.YES_NO_OPTION);

                if (overwriteChoice != JOptionPane.YES_OPTION) {
                    return;
                }
            }

            generateTicketPdf(reservation, passengers, file);

            JOptionPane.showMessageDialog(
                    this,
                    "Digital ticket downloaded successfully:\n"
                            + file.getAbsolutePath(),
                    "Download Successful",
                    JOptionPane.INFORMATION_MESSAGE);

        } catch (SQLException | IOException exception) {

            JOptionPane.showMessageDialog(
                    this,
                    "Unable to generate the digital ticket: "
                            + exception.getMessage(),
                    "Download Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    // Creates a PDF document containing reservation and passenger details.
    private void generateTicketPdf(
            Reservation reservation,
            List<ReservationPassenger> passengers,
            java.io.File file) throws IOException {

        try (PDDocument document = new PDDocument()) {

            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);

            try (PDPageContentStream content = new PDPageContentStream(document, page)) {

                float y = 790;

                writePdfLine(
                        content,
                        "ONLINE RESERVATION SYSTEM",
                        20,
                        true,
                        45,
                        y);

                y -= 35;

                writePdfLine(
                        content,
                        "DIGITAL TRAIN TICKET",
                        16,
                        true,
                        45,
                        y);

                y -= 35;

                writePdfLine(
                        content,
                        "PNR: " + reservation.getPnr(),
                        12,
                        true,
                        45,
                        y);

                y -= 30;

                writePdfLine(content, "TRAIN DETAILS", 13, true, 45, y);
                y -= 22;

                writePdfLine(content,
                        "Train Number: " + reservation.getTrainNumber(),
                        11, false, 45, y);
                y -= 20;

                writePdfLine(content,
                        "Train Name: " + reservation.getTrainName(),
                        11, false, 45, y);
                y -= 20;

                writePdfLine(content,
                        "Route: " + reservation.getSource()
                                + " to " + reservation.getDestination(),
                        11, false, 45, y);
                y -= 20;

                writePdfLine(content,
                        "Journey Date: " + reservation.getJourneyDate(),
                        11, false, 45, y);
                y -= 20;

                writePdfLine(content,
                        "Departure: " + reservation.getDepartureTime()
                                + "    Arrival: " + reservation.getArrivalTime(),
                        11, false, 45, y);
                y -= 20;

                writePdfLine(content,
                        "Class: " + reservation.getClassType(),
                        11, false, 45, y);
                y -= 20;

                writePdfLine(content,
                        "Booking Date: " + reservation.getBookingDate(),
                        11, false, 45, y);
                y -= 20;

                writePdfLine(content,
                        "Passenger Count: " + reservation.getPassengerCount(),
                        11, false, 45, y);
                y -= 20;

                writePdfLine(content,
                        "Total Fare: Rs. " + reservation.getTotalFare(),
                        11, true, 45, y);
                y -= 20;

                writePdfLine(content,
                        "Booking Status: " + reservation.getStatus(),
                        11, true, 45, y);
                y -= 35;

                writePdfLine(content, "PASSENGER DETAILS", 13, true, 45, y);
                y -= 25;

                for (int i = 0; i < passengers.size(); i++) {

                    ReservationPassenger passenger = passengers.get(i);

                    writePdfLine(content,
                            "Passenger " + (i + 1) + ": "
                                    + passenger.getPassengerName(),
                            11, true, 45, y);
                    y -= 18;

                    writePdfLine(content,
                            "DOB: " + passenger.getDateOfBirth()
                                    + "    Gender: " + passenger.getGender(),
                            10, false, 60, y);
                    y -= 18;

                    writePdfLine(content,
                            "Seat Number: "
                                    + (passenger.getSeatNumber() == null
                                            ? "Not Assigned"
                                            : passenger.getSeatNumber()),
                            10, false, 60, y);
                    y -= 25;
                }

                writePdfLine(content,
                        "Please keep this ticket for your journey.",
                        10, false, 45, Math.max(y, 45));
            }

            document.save(file);
        }
    }

    // Writes one line of text into the PDF.
    private void writePdfLine(
            PDPageContentStream content,
            String text,
            int fontSize,
            boolean bold,
            float x,
            float y) throws IOException {

        PDType1Font font = new PDType1Font(
                bold
                        ? Standard14Fonts.FontName.HELVETICA_BOLD
                        : Standard14Fonts.FontName.HELVETICA);

        String safeText = text.replaceAll("[^\\x20-\\x7E]", "?");

        content.beginText();
        content.setFont(font, fontSize);
        content.newLineAtOffset(x, y);
        content.showText(safeText);
        content.endText();
    }
}
