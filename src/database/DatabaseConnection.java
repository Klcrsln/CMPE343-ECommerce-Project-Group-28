
package database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseConnection {

    private static final String DEFAULT_URL =
           "jdbc:mysql://localhost:3306/ecommerce_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Europe/Istanbul";

    public static Connection getConnection() throws SQLException {

        String url = System.getenv("DB_URL");
        String user = System.getenv("DB_USER");
        String password = System.getenv("DB_PASSWORD");

        if (url == null || url.isEmpty()) {
            url = DEFAULT_URL;
        }

        if (user == null || password == null) {
            throw new SQLException(
                    "Database credentials are not configured. Set DB_USER and DB_PASSWORD."
            );
        }

        return DriverManager.getConnection(url, user, password);
    }
}
