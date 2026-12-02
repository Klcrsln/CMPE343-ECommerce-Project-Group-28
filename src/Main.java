
import database.DatabaseInitializer;
import util.InputHandler;

public class Main {

    public static void main(String[] args) {

        showWelcomeScreen();

        boolean databaseReady = DatabaseInitializer.initialize();

        if (!databaseReady) {
            System.out.println("Application could not start.");
            return;
        }

        System.out.println("Application started successfully!");

        showMainMenu();
    }

    private static void showWelcomeScreen() {
        System.out.println("\n");
        System.out.println("\u001B[35m       ✦ WELCOME ✦\u001B[0m");
        System.out.println("\u001B[36m    H E P S I T R E N D\u001B[0m");
        System.out.println("\u001B[33m  ✧ SHOP • SAVE • ENJOY ✧\u001B[0m");
        System.out.println("\u001B[32m  Your shopping journey starts here!\u001B[0m");
        System.out.println("\n");
    }

    private static void showMainMenu() {

        boolean running = true;

        while (running) {

            System.out.println("\n========== MAIN MENU ==========");
            System.out.println("1. Login");
            System.out.println("2. Register");
            System.out.println("3. Exit");
            System.out.println("===============================");

            int choice = InputHandler.readInt("Choose an option: ");

            switch (choice) {

                case 1:
                    System.out.println("Login module will be integrated soon.");
                    break;

                case 2:
                    System.out.println("Registration module will be integrated soon.");
                    break;

                case 3:
                    running = false;
                    System.out.println("Thank you for visiting HepsiTrend!");
                    break;

                default:
                    System.out.println("Invalid choice! Please select 1, 2 or 3.");
            }
        }
    }
}
