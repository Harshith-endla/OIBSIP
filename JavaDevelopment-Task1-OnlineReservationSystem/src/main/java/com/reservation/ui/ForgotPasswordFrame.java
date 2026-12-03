
package com.reservation.ui;

import com.reservation.service.AuthenticationService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.security.GeneralSecurityException;
import java.sql.SQLException;
import java.util.Arrays;

public class ForgotPasswordFrame extends JFrame {

    private final AuthenticationService authenticationService;

    private JTextField emailField;
    private JTextField phoneField;
    private JPasswordField newPasswordField;
    private JPasswordField confirmPasswordField;

    public ForgotPasswordFrame() {

        authenticationService = new AuthenticationService();

        setTitle("Online Reservation System - Reset Password");
        setSize(450, 430);
        setLocationRelativeTo(null);
        setResizable(false);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        JPanel formPanel = new JPanel(new GridLayout(9, 1, 8, 7));
        formPanel.setBackground(Color.WHITE);
        formPanel.setBorder(new EmptyBorder(20, 30, 10, 30));

        JLabel titleLabel = new JLabel(
                "RESET YOUR PASSWORD",
                SwingConstants.CENTER);

        titleLabel.setFont(new Font("Arial", Font.BOLD, 19));

        emailField = new JTextField();
        phoneField = new JTextField();
        newPasswordField = new JPasswordField();
        confirmPasswordField = new JPasswordField();

        formPanel.add(titleLabel);

        formPanel.add(new JLabel("Registered Email Address"));
        formPanel.add(emailField);

        formPanel.add(new JLabel("Registered Phone Number"));
        formPanel.add(phoneField);

        formPanel.add(new JLabel("New Password"));
        formPanel.add(newPasswordField);

        formPanel.add(new JLabel("Confirm New Password"));
        formPanel.add(confirmPasswordField);

        JButton resetButton = new JButton("Reset Password");

        resetButton.setFont(new Font("Arial", Font.BOLD, 14));
        resetButton.setBackground(new Color(37, 99, 235));
        resetButton.setForeground(Color.WHITE);
        resetButton.setFocusPainted(false);

        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBackground(Color.WHITE);
        mainPanel.add(formPanel, BorderLayout.CENTER);

        JPanel buttonPanel = new JPanel(
                new FlowLayout(FlowLayout.CENTER));

        buttonPanel.setBackground(Color.WHITE);
        buttonPanel.add(resetButton);

        mainPanel.add(buttonPanel, BorderLayout.SOUTH);

        add(mainPanel);

        resetButton.addActionListener(
                e -> handlePasswordReset());
    }

    private void handlePasswordReset() {

        char[] newPassword = newPasswordField.getPassword();

        char[] confirmPassword = confirmPasswordField.getPassword();

        try {

            String email = emailField.getText().trim();
            String phone = phoneField.getText().trim();

            if (email.isEmpty() || phone.isEmpty()
                    || newPassword.length == 0
                    || confirmPassword.length == 0) {

                JOptionPane.showMessageDialog(
                        this,
                        "Please complete all fields.",
                        "Validation Error",
                        JOptionPane.WARNING_MESSAGE);

                return;
            }

            if (!Arrays.equals(newPassword, confirmPassword)) {

                JOptionPane.showMessageDialog(
                        this,
                        "Passwords do not match.",
                        "Validation Error",
                        JOptionPane.WARNING_MESSAGE);

                return;
            }

            boolean updated = authenticationService.resetPassword(
                    email,
                    phone,
                    newPassword);

            if (updated) {

                JOptionPane.showMessageDialog(
                        this,
                        "Password reset successfully. "
                                + "You can now log in.",
                        "Success",
                        JOptionPane.INFORMATION_MESSAGE);

                dispose();

            } else {

                JOptionPane.showMessageDialog(
                        this,
                        "The email address and phone number "
                                + "do not match a registered account.",
                        "Account Not Found",
                        JOptionPane.ERROR_MESSAGE);
            }

        } catch (IllegalArgumentException e) {

            JOptionPane.showMessageDialog(
                    this,
                    e.getMessage(),
                    "Validation Error",
                    JOptionPane.WARNING_MESSAGE);

        } catch (SQLException | GeneralSecurityException e) {

            e.printStackTrace();

            JOptionPane.showMessageDialog(
                    this,
                    "Unable to reset password. Please try again.",
                    "Reset Error",
                    JOptionPane.ERROR_MESSAGE);

        } finally {

            Arrays.fill(newPassword, '\0');
            Arrays.fill(confirmPassword, '\0');

            newPasswordField.setText("");
            confirmPasswordField.setText("");
        }
    }
}
