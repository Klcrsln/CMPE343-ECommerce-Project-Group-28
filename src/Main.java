import database.DatabaseInitializer;
import menu.RoleMenu;
import model.User;
import service.AuthService;
import util.InputHandler;

import java.sql.SQLException;

/**
 * Application entry point and public login/registration menu.
 */
public class Main {

    private static final AuthService authService = new AuthService();

    public static void main(String[] args) {
        showWelcomeScreen();

        if (!DatabaseInitializer.initialize()) {
            System.out.println("Application could not start. Check the database configuration.");
            return;
        }

        System.out.println("Application started successfully!");
        showMainMenu();
        System.out.println("Thank you for visiting HepsiTrend!");
    }

    private static void showWelcomeScreen() {
        System.out.println("\n");
        System.out.println("\u001B[35m       ✦ WELCOME ✦\u001B[0m");
        System.out.println("\u001B[36m    H E P S I T R E N D\u001B[0m");
        System.out.println("\u001B[33m  ✧ SHOP • SAVE • ENJOY ✧\u001B[0m");
        System.out.println("\u001B[32m  Your shopping journey starts here!\u001B[0m");
        System.out.println();
    }

    private static void showMainMenu() {
        boolean running = true;

        while (running) {
            System.out.println("\n========== MAIN MENU ==========");
            System.out.println("1. Login");
            System.out.println("2. Register as Customer");
            System.out.println("0. Exit");
            System.out.println("===============================");

            int choice = InputHandler.readInt("Choose an option: ");
            switch (choice) {
                case 1:
                    login();
                    break;
                case 2:
                    register();
                    break;
                case 0:
                    running = false;
                    return;
                default:
                    System.out.println("Invalid choice. Please select 0, 1, or 2.");
            }
        }
    }

    private static void login() {
        while (true) {
            System.out.println("\n=== LOGIN ===");
            String username = InputHandler.readString("Username (leave blank to return): ");
            if (username.isEmpty()) {
                return;
            }

            String password = InputHandler.readString("Password: ");
            try {
                User user = authService.login(username, password);
                if (user == null) {
                    System.out.println("Incorrect username or password.");
                    if (!InputHandler.readYesNo("Would you like to try again? (yes/no): ")) {
                        return;
                    }
                    continue;
                }

                System.out.println("Welcome, " + user.getFullName() + "!");
                RoleMenu.show(user);
                return;
            } catch (SQLException e) {
                System.out.println("Login failed because of a database error: " + e.getMessage());
                return;
            }
        }
    }

    private static void register() {
        while (true) {
            System.out.println("\n=== CUSTOMER REGISTRATION ===");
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
                System.out.println("Registration successful. Welcome, " + user.getFullName() + "!");
                RoleMenu.show(user);
                return;
            } catch (IllegalArgumentException e) {
                System.out.println("Registration error: " + e.getMessage());
                if (!InputHandler.readYesNo("Would you like to try registering again? (yes/no): ")) {
                    return;
                }
            } catch (SQLException e) {
                System.out.println("Registration failed because of a database error: " + e.getMessage());
                return;
            }
        }
    }
}
