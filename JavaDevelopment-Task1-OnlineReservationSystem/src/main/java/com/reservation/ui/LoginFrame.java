
package com.reservation.ui;

import com.reservation.constants.UserRole;
import com.reservation.model.User;
import com.reservation.service.AuthenticationService;
import com.reservation.util.ValidationUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.security.GeneralSecurityException;
import java.sql.SQLException;
import java.util.Arrays;

public class LoginFrame extends JFrame {

    private final AuthenticationService authenticationService;

    private JTextField emailField;
    private JPasswordField passwordField;

    public LoginFrame() {
        authenticationService = new AuthenticationService();
        initializeUI();
    }

    // Configures the login window.
    private void initializeUI() {

        setTitle("Online Reservation System - Login");
        setSize(450, 400);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setResizable(false);

        JPanel mainPanel = new JPanel(new BorderLayout(15, 15));
        mainPanel.setBorder(new EmptyBorder(25, 35, 25, 35));
        mainPanel.setBackground(Color.WHITE);

        JLabel titleLabel = new JLabel(
                "ONLINE RESERVATION SYSTEM",
                SwingConstants.CENTER);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 20));

        JPanel headingPanel = new JPanel(new GridLayout(1, 1));
        headingPanel.setBackground(Color.WHITE);
        headingPanel.add(titleLabel);

        mainPanel.add(headingPanel, BorderLayout.NORTH);

        JPanel formPanel = new JPanel(new GridLayout(4, 1, 5, 5));
        formPanel.setBackground(Color.WHITE);

        emailField = new JTextField();
        passwordField = new JPasswordField();

        addField(formPanel, "Email Address", emailField);
        addField(formPanel, "Password", passwordField);

        mainPanel.add(formPanel, BorderLayout.CENTER);

        JButton loginButton = new JButton("Login");
        JButton registerButton = new JButton("Register");
        JButton forgotPasswordButton = new JButton("Forgot Password");

        loginButton.setFont(new Font("Arial", Font.BOLD, 14));
        registerButton.setFont(new Font("Arial", Font.PLAIN, 14));
        forgotPasswordButton.setFont(new Font("Arial", Font.PLAIN, 13));

        loginButton.setBackground(new Color(37, 99, 235));
        loginButton.setForeground(Color.WHITE);
        loginButton.setFocusPainted(false);

        JPanel buttonPanel = new JPanel(new GridLayout(3, 1, 8, 8));
        buttonPanel.setBackground(Color.WHITE);
        buttonPanel.add(loginButton);
        buttonPanel.add(registerButton);
        buttonPanel.add(forgotPasswordButton);

        mainPanel.add(buttonPanel, BorderLayout.SOUTH);

        add(mainPanel);

        loginButton.addActionListener(e -> handleLogin());
        registerButton.addActionListener(e -> openRegistration());
        forgotPasswordButton.addActionListener(e -> openForgotPassword());

        getRootPane().setDefaultButton(loginButton);
    }

    // Adds a label and input field to the login form.
    private void addField(
            JPanel panel,
            String labelText,
            JComponent inputField) {

        JLabel label = new JLabel(labelText);
        label.setFont(new Font("Arial", Font.PLAIN, 13));

        inputField.setFont(new Font("Arial", Font.PLAIN, 14));

        panel.add(label);
        panel.add(inputField);
    }

    // Handles user login.
    private void handleLogin() {

        String email = emailField.getText().trim();
        char[] password = passwordField.getPassword();

        try {

            if (ValidationUtil.isBlank(email) || password.length == 0) {

                JOptionPane.showMessageDialog(
                        this,
                        "Please enter both email and password.",
                        "Validation Error",
                        JOptionPane.WARNING_MESSAGE);

                return;
            }

            if (!ValidationUtil.isValidEmail(email)) {

                JOptionPane.showMessageDialog(
                        this,
                        "Please enter a valid email address.",
                        "Validation Error",
                        JOptionPane.WARNING_MESSAGE);

                emailField.requestFocusInWindow();
                return;
            }

            User user = authenticationService.login(email, password);

            if (user == null) {

                JOptionPane.showMessageDialog(
                        this,
                        "Invalid email or password.",
                        "Login Failed",
                        JOptionPane.ERROR_MESSAGE);

                return;
            }

            JOptionPane.showMessageDialog(
                    this,
                    "Welcome, " + user.getFullName() + "!",
                    "Login Successful",
                    JOptionPane.INFORMATION_MESSAGE);

            if (UserRole.ADMIN.equals(user.getRole())) {

                AdminDashboardFrame adminDashboard = new AdminDashboardFrame(user);

                adminDashboard.setVisible(true);

            } else {

                DashboardFrame userDashboard = new DashboardFrame(user);

                userDashboard.setVisible(true);
            }

            dispose();

        } catch (SQLException e) {

            JOptionPane.showMessageDialog(
                    this,
                    "Unable to log in because of a database error.",
                    "Database Error",
                    JOptionPane.ERROR_MESSAGE);

            e.printStackTrace();

        } catch (GeneralSecurityException e) {

            JOptionPane.showMessageDialog(
                    this,
                    "Unable to verify the password securely.",
                    "Login Error",
                    JOptionPane.ERROR_MESSAGE);

            e.printStackTrace();

        } finally {

            Arrays.fill(password, '\0');
            passwordField.setText("");
        }
    }

    // Opens the registration window.
    private void openRegistration() {

        RegisterFrame registerFrame = new RegisterFrame();
        registerFrame.setVisible(true);

        dispose();
    }

    // Opens the forgot-password window.
    private void openForgotPassword() {

        ForgotPasswordFrame forgotPasswordFrame = new ForgotPasswordFrame();

        forgotPasswordFrame.setVisible(true);

        dispose();
    }
}
