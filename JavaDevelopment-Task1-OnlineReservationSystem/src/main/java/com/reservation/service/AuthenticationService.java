package com.reservation.service;

import com.reservation.model.User;
import com.reservation.constants.UserRole;
import com.reservation.repository.UserRepository;
import com.reservation.security.PasswordUtil;

import java.security.GeneralSecurityException;
import java.sql.SQLException;

public class AuthenticationService {

    private final UserRepository userRepository;

    public AuthenticationService() {
        this.userRepository = new UserRepository();
    }

    public AuthenticationService(UserRepository userRepository) {
        if (userRepository == null) {
            throw new IllegalArgumentException(
                    "User repository cannot be null.");
        }

        this.userRepository = userRepository;
    }

    public User registerUser(
            String fullName,
            String email,
            String phone,
            char[] password) throws SQLException, GeneralSecurityException {

        if (fullName == null || fullName.isBlank()
                || email == null || email.isBlank()
                || phone == null || phone.isBlank()
                || password == null || password.length == 0) {

            throw new IllegalArgumentException("All fields are required.");
        }

        // Trim text fields before validating them.
        String cleanedName = fullName.trim();
        String cleanedEmail = email.trim();
        String cleanedPhone = phone.trim();

        if (!isValidEmail(cleanedEmail)) {
            throw new IllegalArgumentException("Invalid email address.");
        }

        if (!isValidPhone(cleanedPhone)) {
            throw new IllegalArgumentException("Invalid phone number.");
        }

        if (!isStrongPassword(password)) {
            throw new IllegalArgumentException(
                    "Password must contain at least 8 characters, "
                            + "including uppercase, lowercase, digit and special character.");
        }

        // Reject duplicate email before attempting database insertion.
        if (userRepository.findByEmail(cleanedEmail) != null) {
            throw new IllegalArgumentException(
                    "An account with this email already exists.");
        }

        String passwordHash = PasswordUtil.hashPassword(password);

        User user = new User(
                0,
                cleanedName,
                cleanedEmail,
                cleanedPhone,
                passwordHash,
                UserRole.USER);

        return userRepository.registerUser(user);
    }

    public User login(String email, char[] password)
            throws SQLException, GeneralSecurityException {

        if (email == null || email.isBlank()
                || password == null || password.length == 0) {
            return null;
        }

        User user = userRepository.findByEmail(email.trim());

        if (user == null) {
            return null;
        }

        boolean passwordMatches = PasswordUtil.verifyPassword(
                password,
                user.getPasswordHash());

        return passwordMatches ? user : null;
    }

    /**
     * Resets a user's password after matching their registered email
     * and phone number.
     */
    public boolean resetPassword(
            String email,
            String phone,
            char[] newPassword)
            throws SQLException, GeneralSecurityException {

        if (email == null || email.isBlank()
                || phone == null || phone.isBlank()
                || newPassword == null || newPassword.length == 0) {

            throw new IllegalArgumentException("All fields are required.");
        }

        String cleanedEmail = email.trim();
        String cleanedPhone = phone.trim();

        if (!isValidEmail(cleanedEmail)) {
            throw new IllegalArgumentException("Invalid email address.");
        }

        if (!isValidPhone(cleanedPhone)) {
            throw new IllegalArgumentException("Invalid phone number.");
        }

        if (!isStrongPassword(newPassword)) {
            throw new IllegalArgumentException(
                    "Password must contain at least 8 characters, "
                            + "including uppercase, lowercase, digit and special character.");
        }

        String passwordHash = PasswordUtil.hashPassword(newPassword);

        return userRepository.updatePasswordHash(
                cleanedEmail,
                cleanedPhone,
                passwordHash);
    }

    private boolean isValidEmail(String email) {

        return email.matches(
                "^[A-Za-z0-9+_.-]+@[A-Za-z0-9-]+(?:\\.[A-Za-z]{2,})+$");
    }

    private boolean isValidPhone(String phone) {

        return phone.matches(
                "^(\\+91[- ]?)?[6-9][0-9]{9}$");
    }

    private boolean isStrongPassword(char[] password) {

        if (password.length < 8) {
            return false;
        }

        boolean hasUpper = false;
        boolean hasLower = false;
        boolean hasDigit = false;
        boolean hasSpecial = false;

        for (char c : password) {

            if (Character.isUpperCase(c)) {
                hasUpper = true;

            } else if (Character.isLowerCase(c)) {
                hasLower = true;

            } else if (Character.isDigit(c)) {
                hasDigit = true;

            } else if (isSpecialCharacter(c)) {
                hasSpecial = true;
            }
        }

        return hasUpper && hasLower && hasDigit && hasSpecial;
    }

    private boolean isSpecialCharacter(char c) {

        // Whitespace must not count as a special character.
        return !Character.isLetterOrDigit(c)
                && !Character.isWhitespace(c);
    }
}
