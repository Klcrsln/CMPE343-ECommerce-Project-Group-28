import database.DatabaseInitializer;
import menu.RoleMenu;
import model.User;
import service.AuthService;
import util.ConsoleUI;
import util.InputHandler;

import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;

/**
 * Application entry point and public login/registration menu.
 */
public class Main {

    private static final AuthService authService = new AuthService();

    /**
     * Starts the application: UTF-8 console, startup animation, login loop and
     * shutdown animation.
     *
     * @param args command-line arguments (unused)
     */
    public static void main(String[] args) {
        System.setOut(new PrintStream(new FileOutputStream(FileDescriptor.out), true, StandardCharsets.UTF_8));
        ConsoleUI.playStartup();

        if (!DatabaseInitializer.initialize()) {
            ConsoleUI.error("Application could not start. Check the database configuration.");
            return;
        }

        showMainMenu();
        ConsoleUI.playShutdown();
    }

    private static void showMainMenu() {
        while (true) {
            ConsoleUI.title("MAIN MENU");
            ConsoleUI.menuOption(1, "Login");
            ConsoleUI.menuOption(2, "Register as Customer");
            ConsoleUI.menuOption(0, "Exit");

            int choice = InputHandler.readInt("Choose an option: ");
            switch (choice) {
                case 1:
                    login();
                    break;
                case 2:
                    register();
                    break;
                case 0:
                    return;
                default:
                    ConsoleUI.error("Invalid choice. Please select 0, 1, or 2.");
            }
        }
    }

    private static void login() {
        while (true) {
            ConsoleUI.title("LOGIN");
            String username = InputHandler.readString("Username (leave blank to return): ");
            if (username.isEmpty()) {
                return;
            }

            String password = InputHandler.readString("Password: ");
            try {
                User user = authService.login(username, password);
                if (user == null) {
                    ConsoleUI.error("Incorrect username or password.");
                    if (!InputHandler.readYesNo("Would you like to try again? (yes/no): ")) {
                        return;
                    }
                    continue;
                }

                ConsoleUI.success("Welcome, " + user.getFullName() + "!");
                RoleMenu.show(user);
                return;
            } catch (SQLException e) {
                ConsoleUI.error("Login failed because of a database error: " + e.getMessage());
                return;
            }
        }
    }

    private static void register() {
        while (true) {
            ConsoleUI.title("CUSTOMER REGISTRATION");
            System.out.println("Username: 3-50 chars (letters, digits, '.', '_', '-'). Leave blank to cancel.");
            String username = InputHandler.readString("Username: ");
            if (username.isEmpty()) {
                return;
            }

            String password = InputHandler.readString("Password (1-72 UTF-8 bytes): ");
            String name = InputHandler.readString("First name: ");
            String surname = InputHandler.readString("Surname: ");
            String email = InputHandler.readString("Email (e.g. name@example.com): ");

            try {
                User user = authService.register(username, password, name, surname, email);
                ConsoleUI.success("Registration successful. Welcome, " + user.getFullName() + "!");
                RoleMenu.show(user);
                return;
            } catch (IllegalArgumentException e) {
                ConsoleUI.error("Registration error: " + e.getMessage());
                if (!InputHandler.readYesNo("Would you like to try registering again? (yes/no): ")) {
                    return;
                }
            } catch (SQLException e) {
                ConsoleUI.error("Registration failed because of a database error: " + e.getMessage());
                return;
            }
        }
    }
}
