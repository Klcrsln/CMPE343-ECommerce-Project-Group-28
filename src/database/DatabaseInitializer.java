package database;

import util.ConsoleUI;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Verifies database connectivity during application startup.
 */
public final class DatabaseInitializer {

    private DatabaseInitializer() {
    }

    /**
     * Opens and closes a test connection to ensure MySQL is reachable.
     *
     * @return true if the database connection succeeds
     */
    public static boolean initialize() {
        try (Connection connection = DatabaseConnection.getConnection()) {
            if (connection != null && !connection.isClosed()) {
                return true;
            }
        } catch (SQLException e) {
            ConsoleUI.error("Database connection failed: " + e.getMessage());
        }
        return false;
    }
}
