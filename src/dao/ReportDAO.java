package dao;

import database.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Retrieves read-only report data.
 */
public class ReportDAO {

    /**
     * Lists users for the administrator without exposing password hashes.
     *
     * @return user rows containing ID, username, name, email, role, status and creation date
     * @throws SQLException if the users cannot be listed
     */
    public List<String[]> listUsers() throws SQLException {
        String sql = "SELECT user_id, username, CONCAT(name, ' ', surname) AS full_name, email, "
                + "role, seller_status, created_at FROM users ORDER BY user_id";
        List<String[]> users = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet results = statement.executeQuery()) {
            while (results.next()) {
                users.add(new String[] {
                        results.getString("user_id"), results.getString("username"),
                        results.getString("full_name"), results.getString("email"),
                        results.getString("role"), results.getString("seller_status"),
                        results.getString("created_at")
                });
            }
        }
        return users;
    }
}
