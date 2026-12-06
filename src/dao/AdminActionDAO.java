package dao;

import database.DatabaseConnection;
import model.AdminAction;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * Finds and reverts the administrative actions recorded in admin_actions.
 */
public class AdminActionDAO {

    /**
     * Finds the admin's most recent action that has not been undone.
     *
     * @param adminId the admin
     * @return the action, or null if there is none
     * @throws SQLException on database failure
     */
    public AdminAction findLastUndoable(int adminId) throws SQLException {
        String sql = "SELECT a.action_id, a.target_user_id, u.username, a.action_type, a.old_status, a.new_status, "
                + "a.old_role, a.new_role FROM admin_actions a JOIN users u ON u.user_id = a.target_user_id "
                + "WHERE a.admin_id = ? AND a.is_undone = FALSE "
                + "AND u.role = a.new_role AND u.seller_status = a.new_status "
                + "AND a.action_id = (SELECT MAX(a2.action_id) FROM admin_actions a2 "
                + "WHERE a2.target_user_id = a.target_user_id AND a2.is_undone = FALSE) "
                + "ORDER BY a.action_id DESC LIMIT 1";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement s = c.prepareStatement(sql)) {
            s.setInt(1, adminId);
            try (ResultSet r = s.executeQuery()) {
                if (!r.next()) {
                    return null;
                }
                return new AdminAction(r.getInt(1), r.getInt(2), r.getString(3), r.getString(4),
                        r.getString(5), r.getString(6), r.getString(7), r.getString(8));
            }
        }
    }

    /**
     * Restores an applicant only if the administrator still owns the current review.
     *
     * @param adminId the admin who made the action
     * @param action the decision displayed for confirmation
     * @return true if the action was reverted
     * @throws SQLException if the review cannot be reverted
     */
    public boolean undo(int adminId, AdminAction action) throws SQLException {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                // Review takes the same locks: admin account, then applicant.
                if (!lockAdmin(connection, adminId)
                        || !restoreApplicant(connection, action)
                        || !isLatestDecision(connection, action)
                        || !markUndone(connection, adminId, action)) {
                    connection.rollback();
                    return false;
                }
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

    private boolean lockAdmin(Connection connection, int adminId) throws SQLException {
        String sql = "SELECT user_id FROM users WHERE user_id = ? AND role = 'ADMIN' FOR UPDATE";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, adminId);
            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    private boolean restoreApplicant(Connection connection, AdminAction action) throws SQLException {
        String sql = "UPDATE users SET role = ?, seller_status = ? "
                + "WHERE user_id = ? AND role = ? AND seller_status = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, action.getOldRole());
            statement.setString(2, action.getOldStatus());
            statement.setInt(3, action.getTargetUserId());
            statement.setString(4, action.getNewRole());
            statement.setString(5, action.getNewStatus());
            return statement.executeUpdate() == 1;
        }
    }

    private boolean isLatestDecision(Connection connection, AdminAction action) throws SQLException {
        String sql = "SELECT action_id FROM admin_actions WHERE target_user_id = ? AND is_undone = FALSE "
                + "ORDER BY action_id DESC LIMIT 1 FOR UPDATE";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, action.getTargetUserId());
            try (ResultSet result = statement.executeQuery()) {
                return result.next() && result.getInt("action_id") == action.getActionId();
            }
        }
    }

    private boolean markUndone(Connection connection, int adminId, AdminAction action) throws SQLException {
        String sql = "UPDATE admin_actions SET is_undone = TRUE "
                + "WHERE action_id = ? AND admin_id = ? AND target_user_id = ? AND is_undone = FALSE";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, action.getActionId());
            statement.setInt(2, adminId);
            statement.setInt(3, action.getTargetUserId());
            return statement.executeUpdate() == 1;
        }
    }
}
