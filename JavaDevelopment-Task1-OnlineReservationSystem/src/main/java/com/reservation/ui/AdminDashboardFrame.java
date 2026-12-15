
package com.reservation.ui;

import com.reservation.model.User;
import com.reservation.constants.UserRole;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class AdminDashboardFrame extends JFrame {

    private final User user;

    public AdminDashboardFrame(User user) {

        if (user == null || !UserRole.ADMIN.equals(user.getRole())) {
            throw new IllegalArgumentException(
                    "Only administrators can access the dashboard.");
        }

        this.user = user;

        initializeUI();
    }

    // Configure the administrator dashboard.
    private void initializeUI() {

        setTitle("Online Reservation System - Admin Dashboard");
        setSize(650, 610);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);

        JPanel mainPanel = new JPanel(new BorderLayout(15, 15));
        mainPanel.setBorder(new EmptyBorder(25, 30, 25, 30));
        mainPanel.setBackground(Color.WHITE);

        JLabel titleLabel = new JLabel(
                "ADMIN DASHBOARD",
                SwingConstants.CENTER);

        titleLabel.setFont(new Font("Arial", Font.BOLD, 24));

        JLabel welcomeLabel = new JLabel(
                "Welcome, " + user.getFullName(),
                SwingConstants.CENTER);

        welcomeLabel.setFont(new Font("Arial", Font.PLAIN, 16));

        JPanel headingPanel = new JPanel(new GridLayout(2, 1, 5, 5));
        headingPanel.setBackground(Color.WHITE);

        headingPanel.add(titleLabel);
        headingPanel.add(welcomeLabel);

        mainPanel.add(headingPanel, BorderLayout.NORTH);

        // Dashboard navigation buttons.
        JPanel buttonPanel = new JPanel(
                new GridLayout(6, 1, 12, 12));

        buttonPanel.setBackground(Color.WHITE);

        JButton manageTrainsButton = new JButton("Manage Trains");

        JButton manageSchedulesButton = new JButton("Manage Train Schedules");

        JButton manageRoutesButton = new JButton("Manage Stations & Routes");

        JButton manageTrainClassesButton = new JButton("Manage Train Classes");

        JButton viewReservationsButton = new JButton("View Reservations");

        JButton logoutButton = new JButton("Logout");

        JButton[] buttons = {
                manageTrainsButton,
                manageRoutesButton,
                manageSchedulesButton,
                manageTrainClassesButton,
                viewReservationsButton,
                logoutButton
        };

        for (JButton button : buttons) {
            button.setFont(new Font("Arial", Font.BOLD, 15));
            button.setFocusPainted(false);
            buttonPanel.add(button);
        }

        mainPanel.add(buttonPanel, BorderLayout.CENTER);

        add(mainPanel);

        // Button actions.
        manageTrainsButton.addActionListener(
                e -> openManageTrains());

        manageSchedulesButton.addActionListener(
                e -> openManageSchedules());

        manageRoutesButton.addActionListener(
                e -> openManageRoutes());

        manageTrainClassesButton.addActionListener(
                e -> openManageTrainClasses());

        viewReservationsButton.addActionListener(
                e -> openReservations());

        logoutButton.addActionListener(
                e -> logout());
    }

    // Open train management.
    private void openManageTrains() {

        ManageTrainsFrame frame = new ManageTrainsFrame(user);
        frame.setVisible(true);
        dispose();
    }

    // Open train schedule management.
    private void openManageSchedules() {

        ManageTrainSchedulesFrame frame = new ManageTrainSchedulesFrame(user);

        frame.setVisible(true);
        dispose();
    }

    // Open station and fixed-route management.
    private void openManageRoutes() {

        ManageStationsRoutesFrame frame = new ManageStationsRoutesFrame(user);
        frame.setVisible(true);
    }

    // Open train class management.
    private void openManageTrainClasses() {

        ManageTrainClassesFrame frame = new ManageTrainClassesFrame(user);

        frame.setVisible(true);
        dispose();
    }

    // Open reservation management.
    private void openReservations() {

        ViewReservationsFrame frame = new ViewReservationsFrame(user);

        frame.setVisible(true);
        dispose();
    }

    // Log out the administrator.
    private void logout() {

        int choice = JOptionPane.showConfirmDialog(
                this,
                "Are you sure you want to logout?",
                "Confirm Logout",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE);

        if (choice == JOptionPane.YES_OPTION) {

            LoginFrame loginFrame = new LoginFrame();
            loginFrame.setVisible(true);

            dispose();
        }
    }
}