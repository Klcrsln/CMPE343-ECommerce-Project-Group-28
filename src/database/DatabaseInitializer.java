package database;

import java.sql.Connection;
import java.sql.SQLException;

public class DatabaseInitializer {

    public static boolean initialize() {
        try (Connection connection = DatabaseConnection.getConnection()) {

            if (connection != null && !connection.isClosed()) {
                System.out.println("Database is ready!");
                return true;
            }

        } catch (SQLException e) {
            System.out.println("Database initialization failed!");
            e.printStackTrace();
        }

        return false;
    }
}