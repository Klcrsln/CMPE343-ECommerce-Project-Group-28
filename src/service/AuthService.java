package service;

import dao.UserDAO;
import model.User;
import util.PasswordUtil;
import util.ProfileValidator;

import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.regex.Pattern;

/**
 * Handles login and customer registration.
 */
public class AuthService {

    private static final Pattern USERNAME_PATTERN = Pattern.compile("[A-Za-z0-9_.-]{3,50}");
    private final UserDAO userDAO = new UserDAO();

    /**
     * Authenticates a user without revealing whether the username or password was incorrect.
     *
     * @param username account username
     * @param password plain-text password supplied for this login attempt
     * @return authenticated user, or {@code null} when the credentials do not match
     * @throws SQLException if the user record cannot be read
     */
    public User login(String username, String password) throws SQLException {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            return null;
        }

        User user = userDAO.findByUsername(username.trim());
        if (user == null || !PasswordUtil.verifyPassword(password, user.getPasswordHash())) {
            return null;
        }
        return user;
    }

    /**
     * Registers a new customer, hashes the password, then returns the created account.
     *
     * @param username new account username
     * @param password new account password
     * @param name first name
     * @param surname surname
     * @param email email address
     * @return the persisted customer account
     * @throws SQLException if a database operation fails
     * @throws IllegalArgumentException if the values are invalid or already in use
     */
    public User register(String username, String password, String name,
                         String surname, String email) throws SQLException {
        validateRegistration(username, password, name, surname, email);

        String cleanUsername = username.trim();
        String cleanName = name.trim();
        String cleanSurname = surname.trim();
        String cleanEmail = email.trim();

        if (userDAO.usernameExists(cleanUsername)) {
            throw new IllegalArgumentException("That username is already in use.");
        }
        if (userDAO.emailExists(cleanEmail)) {
            throw new IllegalArgumentException("That email address is already in use.");
        }

        String passwordHash = PasswordUtil.hashPassword(password);
        try {
            if (!userDAO.registerUser(cleanUsername, passwordHash, cleanName, cleanSurname, cleanEmail)) {
                throw new SQLException("The account could not be saved.");
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            // A concurrent registration may claim the username/email after the checks above.
            throw new IllegalArgumentException("That username or email address is already in use.", e);
        }

        User createdUser = userDAO.findByUsername(cleanUsername);
        if (createdUser == null) {
            throw new SQLException("The account was saved but could not be loaded.");
        }
        return createdUser;
    }

    /**
     * Validates a username's format and checks that it is not already taken.
     *
     * @param username candidate username
     * @throws IllegalArgumentException if format is invalid or username exists
     * @throws SQLException on database failure
     */
    public void checkUsernameAvailable(String username) throws SQLException {
        if (username == null || !USERNAME_PATTERN.matcher(username.trim()).matches()) {
            throw new IllegalArgumentException(
                    "Username must be 3-50 characters and use only letters, numbers, '.', '_' or '-'.");
        }
        if (userDAO.usernameExists(username.trim())) {
            throw new IllegalArgumentException("That username is already in use.");
        }
    }

    /**
     * Validates password length and non-blank constraints.
     *
     * @param password candidate password
     * @throws IllegalArgumentException if empty or exceeding 72 UTF-8 bytes
     */
    public void validatePassword(String password) {
        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException("Password cannot be empty.");
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("Password cannot exceed 72 UTF-8 bytes.");
        }
    }

    /**
     * Validates an email address's format and checks that it is not already registered.
     *
     * @param email candidate email
     * @throws IllegalArgumentException if format is invalid or email exists
     * @throws SQLException on database failure
     */
    public void checkEmailAvailable(String email) throws SQLException {
        ProfileValidator.validateEmail(email);
        if (userDAO.emailExists(email.trim())) {
            throw new IllegalArgumentException("That email address is already in use.");
        }
    }

    private void validateRegistration(String username, String password,
                                      String name, String surname, String email) {
        if (username == null || !USERNAME_PATTERN.matcher(username.trim()).matches()) {
            throw new IllegalArgumentException(
                    "Username must be 3-50 characters and use only letters, numbers, '.', '_' or '-'.");
        }
        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException("Password cannot be empty.");
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("Password cannot exceed 72 UTF-8 bytes.");
        }
        ProfileValidator.validateName(name);
        ProfileValidator.validateSurname(surname);
        ProfileValidator.validateEmail(email);
    }
}
