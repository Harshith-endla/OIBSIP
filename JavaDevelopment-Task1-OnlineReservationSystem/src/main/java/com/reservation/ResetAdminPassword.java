
package com.reservation;

import com.reservation.security.PasswordUtil;
import com.reservation.database.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.Arrays;
import java.util.Scanner;

public class ResetAdminPassword {

    public static void main(String[] args) throws Exception {

        String email = "harshithvarma.e@gmail.com";

        Scanner scanner = new Scanner(System.in);

        System.out.print("Enter new admin password: ");
        char[] password = scanner.nextLine().toCharArray();

        String hashedPassword = PasswordUtil.hashPassword(password);

        Arrays.fill(password, '\0');

        String sql = """
                    UPDATE Users
                    SET password_hash = ?
                    WHERE email = ? AND role = 'ADMIN'
                """;

        try (Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, hashedPassword);
            statement.setString(2, email);

            int updated = statement.executeUpdate();

            if (updated == 1) {
                System.out.println("Admin password updated successfully!");
            } else {
                System.out.println("Admin account not found.");
            }
        }

        scanner.close();
    }
}
