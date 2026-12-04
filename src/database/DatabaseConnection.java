package database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Provides JDBC connections to the MySQL {@code ecommerce_db} database.
 * Connection settings default to the shared course account and may be overridden via environment variables.
 */
public final class DatabaseConnection {

    private static final String DEFAULT_URL =
            "jdbc:mysql://localhost:3306/ecommerce_db"
            + "?useSSL=false"
            + "&useUnicode=true&characterEncoding=UTF-8"
            + "&serverTimezone=Europe/Istanbul"
            + "&allowPublicKeyRetrieval=true";

    private static final String DEFAULT_USER = "myuser";
    private static final String DEFAULT_PASSWORD = "1234";

    private DatabaseConnection() {
    }

    /**
     * Opens a new JDBC connection to the configured MySQL database.
     *
     * @return an open database connection
     * @throws SQLException if the connection cannot be established
     */
    public static Connection getConnection() throws SQLException {
        String url = getSetting("DB_URL", DEFAULT_URL);
        String user = getSetting("DB_USER", DEFAULT_USER);
        String password = getSetting("DB_PASSWORD", DEFAULT_PASSWORD);

        return DriverManager.getConnection(url, user, password);
    }

    private static String getSetting(String name, String defaultValue) {
        String value = System.getenv(name);

        if (value == null || value.isBlank()) {
            return defaultValue;
        }

        return value.trim();
    }
}
