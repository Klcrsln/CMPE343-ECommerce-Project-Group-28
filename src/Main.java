import database.DatabaseInitializer;
import menu.RoleMenu;
import model.User;
import service.AuthService;
import util.ConsoleAnimations;
import util.ConsoleUI;
import util.InputHandler;
import util.ProfileValidator;
import util.TerminalLauncher;

import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.Arrays;

/**
 * Application entry point and public storefront landing, sign-in and registration pages.
 */
public class Main {

    private static final AuthService authService = new AuthService();

    /**
     * Starts the application: launches a dedicated terminal tab/window when needed, configures UTF-8 output,
     * plays the storefront splash animation, verifies database connectivity and enters the storefront loop.
     *
     * @param args command-line arguments ({@code --inline} runs in the current console)
     */
    public static void main(String[] args) {
        System.setOut(new PrintStream(new FileOutputStream(FileDescriptor.out), true, StandardCharsets.UTF_8));
        TerminalLauncher.run(args, Main::runStorefront);
    }

    private static void runStorefront() {
        ConsoleUI.installCenteredOutput();
        ConsoleAnimations.playStartup();

        if (!DatabaseInitializer.initialize()) {
            ConsoleUI.error("Application could not start. Please check your MySQL connection settings.");
            InputHandler.waitForEnter("Press [Enter] to exit...");
            return;
        }

        showMainMenu();
        ConsoleAnimations.playShutdown();
    }

    private static void showMainMenu() {
        while (true) {
            ConsoleUI.page("Storefront Home", "Home");
            renderHeroBanner();

            ConsoleUI.menuGrid(
                    "Account & Access",
                    Arrays.asList("Sign In to Your Account", "Create Customer Account"),
                    "Exit Storefront"
            );

            int choice = InputHandler.readInt("Select an option: ");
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
                    ConsoleUI.error("Invalid choice. Please select 1, 2, or 0.");
            }
        }
    }

    private static void renderHeroBanner() {
        int inner = ConsoleUI.PAGE_WIDTH - 2;
        System.out.println(ConsoleUI.MUTED + "┌" + "─".repeat(inner) + "┐" + ConsoleUI.RESET);
        System.out.println(ConsoleUI.MUTED + "│" + ConsoleUI.RESET
                + ConsoleUI.center(ConsoleUI.BRAND + ConsoleUI.BOLD
                + "✦  WELCOME TO HEPSITREND — TURKIYE'S TERMINAL MARKETPLACE  ✦" + ConsoleUI.RESET, inner)
                + ConsoleUI.MUTED + "│" + ConsoleUI.RESET);
        System.out.println(ConsoleUI.MUTED + "│" + ConsoleUI.RESET
                + ConsoleUI.center(ConsoleUI.MUTED
                + "Discover Electronics, Home & Furniture and Office Essentials — Fast, Transparent & Reliable"
                + ConsoleUI.RESET, inner)
                + ConsoleUI.MUTED + "│" + ConsoleUI.RESET);
        System.out.println(ConsoleUI.MUTED + "├" + "─".repeat(inner) + "┤" + ConsoleUI.RESET);
        String perks = ConsoleUI.GREEN + "★ First Order: 5% OFF + FREE Shipping" + ConsoleUI.RESET
                + ConsoleUI.MUTED + "   •   " + ConsoleUI.RESET
                + ConsoleUI.CYAN + "★ Free Shipping Over 500 TL" + ConsoleUI.RESET
                + ConsoleUI.MUTED + "   •   " + ConsoleUI.RESET
                + ConsoleUI.YELLOW + "★ +1 Lucky Wheel Spin Every Order" + ConsoleUI.RESET;
        System.out.println(ConsoleUI.MUTED + "│" + ConsoleUI.RESET
                + ConsoleUI.center(perks, inner)
                + ConsoleUI.MUTED + "│" + ConsoleUI.RESET);
        System.out.println(ConsoleUI.MUTED + "└" + "─".repeat(inner) + "┘" + ConsoleUI.RESET);
    }

    private static void login() {
        while (true) {
            ConsoleUI.page("Sign In", "Home > Sign In");
            ConsoleUI.banner(ConsoleUI.BOLD + "Sign in with your HepsiTrend credentials" + ConsoleUI.RESET
                    + ConsoleUI.MUTED + "   (Leave username blank to return to Home)" + ConsoleUI.RESET);
            System.out.println();

            String username = InputHandler.readString("Username: ");
            if (username.isEmpty()) {
                return;
            }

            String password = InputHandler.readString("Password: ");
            try {
                User user = authService.login(username, password);
                if (user == null) {
                    ConsoleUI.error("Incorrect username or password.");
                    if (!InputHandler.readYesNo("Try signing in again? (y/n): ")) {
                        return;
                    }
                    continue;
                }

                ConsoleUI.success("Welcome back, " + user.getFullName() + "!");
                RoleMenu.show(user);
                return;
            } catch (SQLException e) {
                ConsoleUI.error("Sign-in failed due to a database error: " + e.getMessage());
                InputHandler.waitForEnter();
                return;
            }
        }
    }

    private static void register() {
        while (true) {
            ConsoleUI.page("Create Account", "Home > Create Customer Account");
            int inner = ConsoleUI.PAGE_WIDTH - 2;
            System.out.println(ConsoleUI.MUTED + "┌─ " + ConsoleUI.CYAN + ConsoleUI.BOLD + "REGISTRATION GUIDELINES "
                    + ConsoleUI.RESET + ConsoleUI.MUTED + "─".repeat(inner - 26) + "┐" + ConsoleUI.RESET);
            System.out.println(ConsoleUI.MUTED + "│" + ConsoleUI.RESET
                    + ConsoleUI.fit("  • Username : 3–50 characters (letters, digits, '.', '_', '-')   • Leave blank to cancel", inner)
                    + ConsoleUI.MUTED + "│" + ConsoleUI.RESET);
            System.out.println(ConsoleUI.MUTED + "│" + ConsoleUI.RESET
                    + ConsoleUI.fit("  • Password : 1–72 UTF-8 bytes                                   • New accounts get 5% OFF 1st order!", inner)
                    + ConsoleUI.MUTED + "│" + ConsoleUI.RESET);
            System.out.println(ConsoleUI.MUTED + "└" + "─".repeat(inner) + "┘" + ConsoleUI.RESET);
            System.out.println();

            try {
                String username = promptAvailableUsername();
                if (username == null) {
                    return;
                }
                String password = promptValidPassword();
                if (password == null) {
                    return;
                }
                String name = promptValidField("First Name (blank to cancel): ", true);
                if (name == null) {
                    return;
                }
                String surname = promptValidField("Surname (blank to cancel): ", false);
                if (surname == null) {
                    return;
                }
                String email = promptAvailableEmail();
                if (email == null) {
                    return;
                }

                User user = authService.register(username, password, name, surname, email);
                ConsoleUI.success("Account created! Welcome to HepsiTrend, " + user.getFullName() + "!");
                RoleMenu.show(user);
                return;
            } catch (IllegalArgumentException e) {
                ConsoleUI.error(e.getMessage());
                if (!InputHandler.readYesNo("Would you like to try registering again? (y/n): ")) {
                    return;
                }
            } catch (SQLException e) {
                ConsoleUI.error("Registration failed due to a database error: " + e.getMessage());
                InputHandler.waitForEnter();
                return;
            }
        }
    }

    private static String promptAvailableUsername() throws SQLException {
        while (true) {
            String username = InputHandler.readString("Choose Username: ");
            if (username.isEmpty()) {
                return null;
            }
            try {
                authService.checkUsernameAvailable(username);
                return username;
            } catch (IllegalArgumentException e) {
                ConsoleUI.error(e.getMessage());
            }
        }
    }

    private static String promptValidPassword() {
        while (true) {
            String password = InputHandler.readString("Choose Password (blank to cancel): ");
            if (password.isEmpty()) {
                return null;
            }
            try {
                authService.validatePassword(password);
                return password;
            } catch (IllegalArgumentException e) {
                ConsoleUI.error(e.getMessage());
            }
        }
    }

    private static String promptValidField(String prompt, boolean firstName) {
        while (true) {
            String value = InputHandler.readString(prompt);
            if (value.isEmpty()) {
                return null;
            }
            try {
                if (firstName) {
                    ProfileValidator.validateName(value);
                } else {
                    ProfileValidator.validateSurname(value);
                }
                return value;
            } catch (IllegalArgumentException e) {
                ConsoleUI.error(e.getMessage());
            }
        }
    }

    private static String promptAvailableEmail() throws SQLException {
        while (true) {
            String email = InputHandler.readString("Email Address (e.g. name@example.com, blank to cancel): ");
            if (email.isEmpty()) {
                return null;
            }
            try {
                authService.checkEmailAvailable(email);
                return email;
            } catch (IllegalArgumentException e) {
                ConsoleUI.error(e.getMessage());
            }
        }
    }
}
