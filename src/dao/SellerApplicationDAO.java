package dao;

import database.DatabaseConnection;
import model.Role;
import model.SellerApplication;
import model.SellerStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads pending seller applications and records administrative decisions.
 */
public class SellerApplicationDAO {

    private static final String REVIEW_ACTION = "SELLER_APPLICATION_REVIEW";
    private static final String ADMIN_LOCK = "SELECT user_id FROM users WHERE user_id = ? "
            + "AND role = 'ADMIN' FOR SHARE";
    private static final String APPLICANT_LOCK = "SELECT user_id FROM users WHERE user_id = ? "
            + "AND role = 'CUSTOMER' AND seller_status = 'PENDING' FOR UPDATE";

    /**
     * Lists pending applications and the latest review ID for each applicant.
     *
     * @param adminId signed-in administrator's ID
     * @return pending applications visible to the administrator
     * @throws SQLException if the applications cannot be read
     */
    public List<SellerApplication> findPending(int adminId) throws SQLException {
        String sql = "SELECT u.user_id, u.username, u.name, u.surname, "
                + "(SELECT COALESCE(MAX(a.action_id), 0) FROM admin_actions a "
                + "WHERE a.target_user_id = u.user_id AND a.action_type = ?) AS latest_review_id "
                + "FROM users u WHERE u.role = 'CUSTOMER' AND u.seller_status = 'PENDING' "
                + "AND EXISTS (SELECT 1 FROM users WHERE user_id = ? AND role = 'ADMIN') "
                + "ORDER BY u.user_id";
        List<SellerApplication> applications = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, REVIEW_ACTION);
            statement.setInt(2, adminId);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    applications.add(new SellerApplication(rows.getInt("user_id"), rows.getString("username"),
                            rows.getString("name") + " " + rows.getString("surname"), rows.getInt("latest_review_id")));
                }
            }
        }
        return applications;
    }

    /**
     * Saves the decision and its audit record in one transaction.
     *
     * @param adminId signed-in administrator's ID
     * @param application the application selected by the administrator
     * @param approve true to approve or false to reject
     * @return true if the application was current and the decision was saved
     * @throws SQLException if the decision cannot be saved
     */
    public boolean review(int adminId, SellerApplication application, boolean approve) throws SQLException {
        int userId = application.getUserId();
        Role newRole = approve ? Role.SELLER : Role.CUSTOMER;
        SellerStatus newStatus = approve ? SellerStatus.APPROVED : SellerStatus.REJECTED;

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                if (!lockAccount(connection, ADMIN_LOCK, adminId)
                        || !lockAccount(connection, APPLICANT_LOCK, userId)
                        || latestReviewId(connection, userId) != application.getLatestReviewId()) {
                    connection.rollback();
                    return false;
                }

                saveDecision(connection, adminId, userId, newRole, newStatus);
                connection.commit();
                return true;
            } catch (SQLException e) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackError) {
                    e.addSuppressed(rollbackError);
                }
                throw e;
            }
        }
    }

    /**
     * Locks the required account if it still matches the role or status in the query.
     */
    private boolean lockAccount(Connection connection, String sql, int userId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    /**
     * Detects a review which took place after the admin opened the list, even if the user reapplied.
     */
    private int latestReviewId(Connection connection, int userId) throws SQLException {
        String sql = "SELECT COALESCE(MAX(action_id), 0) FROM admin_actions "
                + "WHERE target_user_id = ? AND action_type = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            statement.setString(2, REVIEW_ACTION);
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getInt(1);
            }
        }
    }

    /**
     * Updates the locked account and records its previous and new role and status.
     */
    private void saveDecision(Connection connection, int adminId, int userId,
                              Role newRole, SellerStatus newStatus) throws SQLException {
        String update = "UPDATE users SET role = ?, seller_status = ? WHERE user_id = ?";
        String insert = "INSERT INTO admin_actions "
                + "(admin_id, target_user_id, action_type, old_status, new_status, old_role, new_role) "
                + "VALUES (?, ?, ?, 'PENDING', ?, 'CUSTOMER', ?)";
        try (PreparedStatement change = connection.prepareStatement(update);
             PreparedStatement action = connection.prepareStatement(insert)) {
            change.setString(1, newRole.name());
            change.setString(2, newStatus.name());
            change.setInt(3, userId);
            if (change.executeUpdate() != 1) {
                throw new SQLException("The applicant could not be updated.");
            }

            action.setInt(1, adminId);
            action.setInt(2, userId);
            action.setString(3, REVIEW_ACTION);
            action.setString(4, newStatus.name());
            action.setString(5, newRole.name());
            if (action.executeUpdate() != 1) {
                throw new SQLException("The administrative action could not be recorded.");
            }
        }
    }
}
