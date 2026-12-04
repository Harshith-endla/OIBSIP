
package com.reservation.repository;

import com.reservation.database.DatabaseConnection;
import com.reservation.model.User;
import com.reservation.constants.UserRole;
import com.reservation.security.PasswordUtil;

import java.security.GeneralSecurityException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class UserRepository {

    private final Connection testConnection;

    public UserRepository() {
        this.testConnection = null;
    }

    public UserRepository(Connection testConnection) {
        if (testConnection == null) {
            throw new IllegalArgumentException(
                    "Test connection cannot be null.");
        }

        this.testConnection = testConnection;
    }

    private Connection getConnection() throws SQLException {
        return testConnection != null
                ? testConnection
                : DatabaseConnection.getConnection();
    }

    private void closeConnection(Connection connection)
            throws SQLException {
        if (testConnection == null) {
            connection.close();
        }
    }

    public User registerUser(User user) throws SQLException {
        return register(user, UserRole.USER);
    }

    public User registerUser(
            String fullName,
            String email,
            String phone,
            char[] password)
            throws SQLException, GeneralSecurityException {

        String passwordHash = PasswordUtil.hashPassword(password);

        User user = new User(
                0,
                fullName,
                email,
                phone,
                passwordHash,
                UserRole.USER);

        return registerUser(user);
    }

    public User registerAdmin(User user) throws SQLException {
        return register(user, UserRole.ADMIN);
    }

    public User registerAdmin(
            String fullName,
            String email,
            String phone,
            char[] password)
            throws SQLException, GeneralSecurityException {

        String passwordHash = PasswordUtil.hashPassword(password);

        User admin = new User(
                0,
                fullName,
                email,
                phone,
                passwordHash,
                UserRole.ADMIN);

        return register(admin, UserRole.ADMIN);
    }

    private User register(User user, String role)
            throws SQLException {

        String sql = """
                INSERT INTO Users
                (full_name, email, phone, password_hash, role)
                VALUES (?, ?, ?, ?, ?)
                """;

        Connection connection = getConnection();

        try (PreparedStatement statement = connection.prepareStatement(
                sql,
                PreparedStatement.RETURN_GENERATED_KEYS)) {

            statement.setString(1, user.getFullName());
            statement.setString(2, user.getEmail());
            statement.setString(3, user.getPhone());
            statement.setString(4, user.getPasswordHash());
            statement.setString(5, role);

            int rowsInserted = statement.executeUpdate();

            if (rowsInserted == 0) {
                throw new SQLException("User registration failed.");
            }

            try (ResultSet generatedKeys = statement.getGeneratedKeys()) {

                if (generatedKeys.next()) {
                    return new User(
                            generatedKeys.getInt(1),
                            user.getFullName(),
                            user.getEmail(),
                            user.getPhone(),
                            user.getPasswordHash(),
                            role);
                }
            }

            throw new SQLException(
                    "User registration failed: no ID generated.");

        } finally {
            closeConnection(connection);
        }
    }

    public User findByEmail(String email) throws SQLException {

        String sql = """
                SELECT user_id, full_name, email, phone,
                       password_hash, role
                FROM Users
                WHERE email = ?
                """;

        Connection connection = getConnection();

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, email);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return mapUser(resultSet);
                }
            }

            return null;

        } finally {
            closeConnection(connection);
        }
    }

    public boolean updatePasswordHash(
            String email,
            String phone,
            String passwordHash) throws SQLException {

        String sql = """
                UPDATE Users
                SET password_hash = ?
                WHERE email = ? AND phone = ?
                """;

        Connection connection = getConnection();

        try (PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, passwordHash);
            statement.setString(2, email);
            statement.setString(3, phone);

            return statement.executeUpdate() == 1;

        } finally {
            closeConnection(connection);
        }
    }

    private User mapUser(ResultSet resultSet)
            throws SQLException {

        return new User(
                resultSet.getInt("user_id"),
                resultSet.getString("full_name"),
                resultSet.getString("email"),
                resultSet.getString("phone"),
                resultSet.getString("password_hash"),
                resultSet.getString("role"));
    }
}
