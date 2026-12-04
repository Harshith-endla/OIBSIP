
package com.reservation.service;

import com.reservation.constants.UserRole;
import com.reservation.model.User;
import com.reservation.repository.UserRepository;
import com.reservation.security.PasswordUtil;
import com.reservation.util.ValidationUtil;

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

        if (ValidationUtil.isBlank(fullName)
                || ValidationUtil.isBlank(email)
                || ValidationUtil.isBlank(phone)
                || password == null
                || password.length == 0) {

            throw new IllegalArgumentException("All fields are required.");
        }

        String cleanedName = fullName.trim();
        String cleanedEmail = email.trim();
        String cleanedPhone = phone.trim();

        if (!ValidationUtil.isValidEmail(cleanedEmail)) {
            throw new IllegalArgumentException("Invalid email address.");
        }

        if (!ValidationUtil.isValidPhone(cleanedPhone)) {
            throw new IllegalArgumentException("Invalid phone number.");
        }

        if (!ValidationUtil.isStrongPassword(password)) {
            throw new IllegalArgumentException(
                    "Password must contain at least 8 characters, "
                            + "including uppercase, lowercase, digit and special character.");
        }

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

        if (ValidationUtil.isBlank(email)
                || password == null
                || password.length == 0) {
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

        if (ValidationUtil.isBlank(email)
                || ValidationUtil.isBlank(phone)
                || newPassword == null
                || newPassword.length == 0) {

            throw new IllegalArgumentException("All fields are required.");
        }

        String cleanedEmail = email.trim();
        String cleanedPhone = phone.trim();

        if (!ValidationUtil.isValidEmail(cleanedEmail)) {
            throw new IllegalArgumentException("Invalid email address.");
        }

        if (!ValidationUtil.isValidPhone(cleanedPhone)) {
            throw new IllegalArgumentException("Invalid phone number.");
        }

        if (!ValidationUtil.isStrongPassword(newPassword)) {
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
}
