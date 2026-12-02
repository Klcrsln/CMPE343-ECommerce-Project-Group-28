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

        Role role = Role.valueOf(rs.getString("role"));

        SellerStatus sellerStatus =
                SellerStatus.valueOf(rs.getString("seller_status"));

        LocalDateTime createdAt =
                rs.getTimestamp("created_at").toLocalDateTime();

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
    }
}