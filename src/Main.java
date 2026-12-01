import database.DatabaseInitializer;
import util.InputHandler;

public class Main {

    public static void main(String[] args) {

        System.out.println("\n");
        System.out.println("\u001B[35m       ✦ WELCOME ✦\u001B[0m");
        System.out.println("\u001B[36m    H E P S I T R E N D\u001B[0m");
        System.out.println("\u001B[33m  ✧ SHOP • SAVE • ENJOY ✧\u001B[0m");
        System.out.println("\u001B[32m  Your shopping journey starts here!\u001B[0m");
        System.out.println("\n");

        boolean databaseReady = DatabaseInitializer.initialize();

        if (!databaseReady) {
            System.out.println("Application could not start.");
            return;
        }

        System.out.println("Application started successfully!");

    }
}