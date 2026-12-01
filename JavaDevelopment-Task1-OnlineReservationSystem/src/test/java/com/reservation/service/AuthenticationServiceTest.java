
package com.reservation.service;

import com.reservation.database.DatabaseSchema;
import com.reservation.model.User;
import com.reservation.repository.UserRepository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.*;

class AuthenticationServiceTest {

        private Connection connection;
        private UserRepository userRepository;
        private AuthenticationService authenticationService;

        private static final String STRONG_PASSWORD = "SecurePassword123!";

        @BeforeEach
        void setUp() throws SQLException {

                connection = DriverManager.getConnection("jdbc:sqlite::memory:");

                try (Statement statement = connection.createStatement()) {
                        statement.execute("PRAGMA foreign_keys = ON");
                }

                DatabaseSchema.createTables(connection);

                userRepository = new UserRepository(connection);

                authenticationService = new AuthenticationService(userRepository);
        }

        @AfterEach
        void tearDown() throws SQLException {

                if (connection != null && !connection.isClosed()) {
                        connection.close();
                }
        }

        // Registers a test user before authentication tests.
        private void registerTestUser() throws Exception {

                userRepository.registerUser(
                                "Test User",
                                "test@example.com",
                                "9876543210",
                                STRONG_PASSWORD.toCharArray());
        }

        // ---------------- AUTHENTICATION TESTS ----------------

        @Test
        void shouldLoginWithCorrectCredentials() throws Exception {

                registerTestUser();

                User authenticatedUser = authenticationService.login(
                                "test@example.com",
                                STRONG_PASSWORD.toCharArray());

                assertNotNull(authenticatedUser);
                assertEquals("Test User", authenticatedUser.getFullName());
                assertEquals("test@example.com", authenticatedUser.getEmail());
                assertEquals("USER", authenticatedUser.getRole());
        }

        @Test
        void shouldLoginAdministratorWithCorrectCredentials() throws Exception {

                registerTestUser();

                // Simulate an administrator account created by
                // the authorized admin provisioning process.
                try (Statement statement = connection.createStatement()) {
                        statement.executeUpdate("""
                                        UPDATE Users
                                        SET role = 'ADMIN'
                                        WHERE email = 'test@example.com'
                                        """);
                }

                User authenticatedUser = authenticationService.login(
                                "test@example.com",
                                STRONG_PASSWORD.toCharArray());

                assertNotNull(authenticatedUser);
                assertEquals("ADMIN", authenticatedUser.getRole());
        }

        @Test
        void shouldRejectIncorrectPassword() throws Exception {

                registerTestUser();

                User authenticatedUser = authenticationService.login(
                                "test@example.com",
                                "WrongPassword123!".toCharArray());

                assertNull(authenticatedUser);
        }

        @Test
        void shouldRejectUnknownEmail() throws Exception {

                User authenticatedUser = authenticationService.login(
                                "unknown@example.com",
                                STRONG_PASSWORD.toCharArray());

                assertNull(authenticatedUser);
        }

        @Test
        void shouldRejectEmptyEmail() throws Exception {

                User authenticatedUser = authenticationService.login(
                                " ",
                                STRONG_PASSWORD.toCharArray());

                assertNull(authenticatedUser);
        }

        @Test
        void shouldRejectEmptyPassword() throws Exception {

                User authenticatedUser = authenticationService.login(
                                "test@example.com",
                                new char[0]);

                assertNull(authenticatedUser);
        }

        @Test
        void shouldRejectNullCredentials() throws Exception {

                assertNull(authenticationService.login(
                                null,
                                STRONG_PASSWORD.toCharArray()));

                assertNull(authenticationService.login(
                                "test@example.com",
                                null));

                assertNull(authenticationService.login(
                                null,
                                null));
        }

        @Test
        void shouldRejectInvalidEmailFormatDuringLogin() throws Exception {

                assertNull(authenticationService.login(
                                "harshith",
                                STRONG_PASSWORD.toCharArray()));

                assertNull(authenticationService.login(
                                "harshith@gmail",
                                STRONG_PASSWORD.toCharArray()));

                assertNull(authenticationService.login(
                                "harshith@.com",
                                STRONG_PASSWORD.toCharArray()));
        }

        // ---------------- REGISTRATION TESTS ----------------

        @Test
        void shouldRegisterUserWithValidDetails() throws Exception {

                User registeredUser = authenticationService.registerUser(
                                "New Test User",
                                "newuser@example.com",
                                "9876543210",
                                STRONG_PASSWORD.toCharArray());

                assertNotNull(registeredUser);
                assertTrue(registeredUser.getUserId() > 0);
                assertEquals("New Test User", registeredUser.getFullName());
                assertEquals("newuser@example.com", registeredUser.getEmail());
                assertEquals("9876543210", registeredUser.getPhone());
                assertEquals("USER", registeredUser.getRole());

                User savedUser = userRepository.findByEmail("newuser@example.com");

                assertNotNull(savedUser);
                assertEquals(registeredUser.getUserId(), savedUser.getUserId());
                assertEquals("USER", savedUser.getRole());
        }

        @Test
        void shouldTrimRegistrationTextFields() throws Exception {

                User registeredUser = authenticationService.registerUser(
                                "  New Test User  ",
                                "  newuser@example.com  ",
                                "  9876543210  ",
                                STRONG_PASSWORD.toCharArray());

                assertEquals("New Test User", registeredUser.getFullName());
                assertEquals("newuser@example.com", registeredUser.getEmail());
                assertEquals("9876543210", registeredUser.getPhone());
        }

        @Test
        void shouldRejectBlankFullName() {

                assertThrows(IllegalArgumentException.class, () -> authenticationService.registerUser(
                                " ",
                                "newuser@example.com",
                                "9876543210",
                                STRONG_PASSWORD.toCharArray()));
        }

        @Test
        void shouldRejectBlankEmail() {

                assertThrows(IllegalArgumentException.class, () -> authenticationService.registerUser(
                                "New Test User",
                                " ",
                                "9876543210",
                                STRONG_PASSWORD.toCharArray()));
        }

        @Test
        void shouldRejectBlankPhone() {

                assertThrows(IllegalArgumentException.class, () -> authenticationService.registerUser(
                                "New Test User",
                                "newuser@example.com",
                                " ",
                                STRONG_PASSWORD.toCharArray()));
        }

        @Test
        void shouldRejectNullPassword() {

                assertThrows(IllegalArgumentException.class, () -> authenticationService.registerUser(
                                "New Test User",
                                "newuser@example.com",
                                "9876543210",
                                null));
        }

        @Test
        void shouldRejectEmptyPasswordDuringRegistration() {

                assertThrows(IllegalArgumentException.class, () -> authenticationService.registerUser(
                                "New Test User",
                                "newuser@example.com",
                                "9876543210",
                                new char[0]));
        }

        @Test
        void shouldRejectWeakPasswordsDuringRegistration() {

                String[] weakPasswords = {
                                "password123!",
                                "PASSWORD123!",
                                "PasswordABC!",
                                "Password123",
                                "Ab1!",
                                "Password123456"
                };

                for (String weakPassword : weakPasswords) {

                        assertThrows(
                                        IllegalArgumentException.class,
                                        () -> authenticationService.registerUser(
                                                        "New Test User",
                                                        "newuser@example.com",
                                                        "9876543210",
                                                        weakPassword.toCharArray()),
                                        "Expected weak password to be rejected: "
                                                        + weakPassword);
                }
        }

        // ---------------- SPECIAL CHARACTER VALIDATION TESTS ----------------

        @Test
        void shouldAcceptPasswordContainingActualSpecialCharacter() throws Exception {

                User registeredUser = authenticationService.registerUser(
                                "Special Character User",
                                "specialuser@example.com",
                                "9876543210",
                                "SecurePassword123@".toCharArray());

                assertNotNull(registeredUser);
        }

        @Test
        void shouldRejectPasswordContainingSpaceInsteadOfSpecialCharacter() {

                assertThrows(
                                IllegalArgumentException.class,
                                () -> authenticationService.registerUser(
                                                "Space Test User",
                                                "spaceuser@example.com",
                                                "9876543210",
                                                "SecurePassword123 ".toCharArray()));
        }

        @Test
        void shouldRejectPasswordContainingTabInsteadOfSpecialCharacter() {

                assertThrows(
                                IllegalArgumentException.class,
                                () -> authenticationService.registerUser(
                                                "Tab Test User",
                                                "tabuser@example.com",
                                                "9876543210",
                                                "SecurePassword123\t".toCharArray()));
        }

        @Test
        void shouldRejectInvalidEmailFormatDuringRegistration() {

                assertThrows(IllegalArgumentException.class,
                                () -> authenticationService.registerUser(
                                                "New Test User",
                                                "harshith",
                                                "9876543210",
                                                STRONG_PASSWORD.toCharArray()));

                assertThrows(IllegalArgumentException.class,
                                () -> authenticationService.registerUser(
                                                "New Test User",
                                                "harshith@gmail",
                                                "9876543210",
                                                STRONG_PASSWORD.toCharArray()));

                assertThrows(IllegalArgumentException.class,
                                () -> authenticationService.registerUser(
                                                "New Test User",
                                                "harshith@.com",
                                                "9876543210",
                                                STRONG_PASSWORD.toCharArray()));
        }

        @Test
        void shouldAcceptValidIndianPhoneNumberFormats() throws Exception {

                String[] validPhoneNumbers = {
                                "9876543210",
                                "+919876543210",
                                "+91 9876543210",
                                "+91-9876543210"
                };

                for (int i = 0; i < validPhoneNumbers.length; i++) {

                        User registeredUser = authenticationService.registerUser(
                                        "Phone Test User",
                                        "phoneuser" + i + "@example.com",
                                        validPhoneNumbers[i],
                                        STRONG_PASSWORD.toCharArray());

                        assertNotNull(registeredUser);
                        assertEquals(validPhoneNumbers[i], registeredUser.getPhone());
                }
        }

        @Test
        void shouldRejectInvalidIndianPhoneNumberFormats() {

                String[] invalidPhoneNumbers = {
                                "1234567890",
                                "987654321",
                                "98765432100",
                                "98765ABCDE",
                                "abcdefghij",
                                "+911234567890",
                                "9876 543210"
                };

                for (String phone : invalidPhoneNumbers) {

                        assertThrows(
                                        IllegalArgumentException.class,
                                        () -> authenticationService.registerUser(
                                                        "Phone Test User",
                                                        "invalidphone@example.com",
                                                        phone,
                                                        STRONG_PASSWORD.toCharArray()),
                                        "Expected phone number to be rejected: " + phone);
                }
        }

        @Test
        void shouldRejectDuplicateEmailDuringRegistration() throws Exception {

                registerTestUser();

                IllegalArgumentException exception = assertThrows(
                                IllegalArgumentException.class,
                                () -> authenticationService.registerUser(
                                                "Another User",
                                                "test@example.com",
                                                "9876543211",
                                                "AnotherPassword123!".toCharArray()));

                assertEquals(
                                "An account with this email already exists.",
                                exception.getMessage());

                // Verify that the original account remains unchanged.
                User existingUser = userRepository.findByEmail("test@example.com");

                assertNotNull(existingUser);
                assertEquals("Test User", existingUser.getFullName());
                assertEquals("9876543210", existingUser.getPhone());
        }
}
