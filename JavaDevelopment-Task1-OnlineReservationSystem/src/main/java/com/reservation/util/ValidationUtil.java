
package com.reservation.util;

public final class ValidationUtil {

    private ValidationUtil() {
        // Prevent object creation.
    }

    // Checks whether a string is null, empty, or contains only whitespace.
    public static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    // Validates an email address.
    public static boolean isValidEmail(String email) {
        return email != null && email.matches(
                "^[A-Za-z0-9+_.-]+@[A-Za-z0-9-]+(?:\\.[A-Za-z]{2,})+$");
    }

    // Validates an Indian mobile number, with an optional +91 prefix.
    public static boolean isValidPhone(String phone) {
        return phone != null && phone.matches(
                "^(?:\\+91[ -]?)?[6-9]\\d{9}$");
    }

    // Checks the password strength requirements.
    public static boolean isStrongPassword(char[] password) {

        if (password == null || password.length < 8) {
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

            } else if (!Character.isWhitespace(c)) {
                hasSpecial = true;
            }
        }

        return hasUpper && hasLower && hasDigit && hasSpecial;
    }

    // Checks whether an ID is a valid positive value.
    public static boolean isValidId(int id) {
        return id > 0;
    }
}
