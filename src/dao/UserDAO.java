package dao;

import database.DatabaseConnection;
import model.User;
import model.Customer;
import model.Seller;
import model.Admin;
import model.Role;
import model.SellerStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;

/**
 * Handles database operations for users.
 */
public class UserDAO {

    /**
     * Finds a user by ID.
     *
     * @param userId unique user ID
     * @return the user if found, otherwise null
     * @throws SQLException if a database error occurs
     */
    public User findById(int userId) throws SQLException {

        String sql = "SELECT * FROM users WHERE user_id = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, userId);

            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return mapUser(rs);
                }
            }
        }

        return null;
    }

    /**
     * Finds a user by username.
     *
     * @param username user's username
     * @return the user if found, otherwise null
     * @throws SQLException if a database error occurs
     */
    public User findByUsername(String username) throws SQLException {

        String sql = "SELECT * FROM users WHERE username = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, username);

            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return mapUser(rs);
                }
            }
        }

        return null;
    }

    /**
     * Checks if a username already exists.
     *
     * @param username username to check
     * @return true if the username exists
     * @throws SQLException if a database error occurs
     */
    public boolean usernameExists(String username) throws SQLException {

        String sql = "SELECT 1 FROM users WHERE username = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, username);

            try (ResultSet rs = statement.executeQuery()) {
                return rs.next();
            }
        }
    }

        /**
     * Checks if an email address already exists.
     *
     * @param email email address to check
     * @return true if the email exists
     * @throws SQLException if a database error occurs
     */
        public boolean emailExists(String email) throws SQLException {

            String sql = "SELECT 1 FROM users WHERE email = ?";
    
            try (Connection connection = DatabaseConnection.getConnection();
                 PreparedStatement statement = connection.prepareStatement(sql)) {
    
                statement.setString(1, email);
    
                try (ResultSet rs = statement.executeQuery()) {
                    return rs.next();
                }
            }
        }

    /**
     * Registers a new customer in the database.
     *
     * @param username user's username
     * @param passwordHash hashed password
     * @param name user's first name
     * @param surname user's surname
     * @param email user's email address
     * @return true if the user was registered
     * @throws SQLException if a database error occurs
     */
    public boolean registerUser(String username, String passwordHash,
                                String name, String surname,
                                String email) throws SQLException {

        String sql = "INSERT INTO users "
                + "(username, password_hash, name, surname, email, "
                + "role, seller_status) "
                + "VALUES (?, ?, ?, ?, ?, 'CUSTOMER', 'NONE')";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, username);
            statement.setString(2, passwordHash);
            statement.setString(3, name);
            statement.setString(4, surname);
            statement.setString(5, email);

            return statement.executeUpdate() == 1;
        }
    }

    /**
     * Submits a seller application when the customer is still eligible to apply.
     *
     * @param userId ID of the customer applying
     * @param expectedStatus application status shown to the customer before confirmation
     * @return true if the application was submitted
     * @throws SQLException if a database error occurs
     */
    public boolean submitSellerApplication(int userId, SellerStatus expectedStatus) throws SQLException {
        String sql = "UPDATE users SET seller_status = 'PENDING' "
                + "WHERE user_id = ? AND role = 'CUSTOMER' "
                + "AND seller_status = ? AND seller_status IN ('NONE', 'REJECTED')";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            statement.setString(2, expectedStatus.name());
            return statement.executeUpdate() == 1;
        }
    }

    /**
     * Updates the profile only if the role and profile fields still match the displayed account.
     *
     * @param current the account displayed before editing
     * @param name updated first name
     * @param surname updated surname
     * @param email updated email address
     * @return true if the profile was updated
     * @throws SQLException if the profile cannot be saved
     */
    public boolean updateProfile(User current, String name, String surname, String email) throws SQLException {
        String sql = "UPDATE users SET name = ?, surname = ?, email = ? "
                + "WHERE user_id = ? AND role = ? "
                + "AND CAST(name AS BINARY) = CAST(? AS BINARY) "
                + "AND CAST(surname AS BINARY) = CAST(? AS BINARY) "
                + "AND CAST(email AS BINARY) = CAST(? AS BINARY)";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, name);
            statement.setString(2, surname);
            statement.setString(3, email);
            statement.setInt(4, current.getUserId());
            statement.setString(5, current.getRole().name());
            statement.setString(6, current.getName());
            statement.setString(7, current.getSurname());
            statement.setString(8, current.getEmail());
            return statement.executeUpdate() == 1;
        }
    }

    /**
     * Updates the password hash of a user only if the stored password hash still matches.
     *
     * @param userId target user ID
     * @param expectedHash current BCrypt hash verified before updating
     * @param newHash new BCrypt hash
     * @return true if updated
     * @throws SQLException if a database error occurs
     */
    public boolean updatePassword(int userId, String expectedHash, String newHash) throws SQLException {
        String sql = "UPDATE users SET password_hash = ? WHERE user_id = ? AND password_hash = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, newHash);
            statement.setInt(2, userId);
            statement.setString(3, expectedHash);
            return statement.executeUpdate() == 1;
        }
    }

    /**
     * Converts a database record into a user object.
     *
     * @param rs result set containing user information
     * @return the corresponding user object
     * @throws SQLException if a database error occurs
     */
    private User mapUser(ResultSet rs) throws SQLException {

        int userId = rs.getInt("user_id");
        String username = rs.getString("username");
        String passwordHash = rs.getString("password_hash");
        String name = rs.getString("name");
        String surname = rs.getString("surname");
        String email = rs.getString("email");
    
        LocalDateTime createdAt =
                rs.getTimestamp("created_at").toLocalDateTime();
    
        try {
            Role role = Role.valueOf(rs.getString("role"));
    
            SellerStatus sellerStatus =
                    SellerStatus.valueOf(rs.getString("seller_status"));
    
            switch (role) {
    
                case CUSTOMER:
                    return new Customer(userId, username, passwordHash,
                            name, surname, email, sellerStatus, createdAt);
    
                case SELLER:
                    if (sellerStatus != SellerStatus.APPROVED) {
                        throw new SQLException("Invalid seller status.");
                    }
    
                    return new Seller(userId, username, passwordHash,
                            name, surname, email, createdAt);
    
                case ADMIN:
                    if (sellerStatus != SellerStatus.NONE) {
                        throw new SQLException("Invalid admin status.");
                    }
    
                    return new Admin(userId, username, passwordHash,
                            name, surname, email, createdAt);
    
                default:
                    throw new SQLException("Unknown user role.");
            }
    
        } catch (IllegalArgumentException e) {
            throw new SQLException(
                    "Invalid user data for user ID: " + userId, e);
        }
    }
}