package util;

import java.util.Scanner;

public class InputHandler {

    private static final Scanner scanner = new Scanner(System.in);

    // Reads text input
    public static String readString(String message) {
        System.out.print(message);
        return scanner.nextLine().trim();
    }

    // Reads an integer safely
    public static int readInt(String message) {
        while (true) {
            System.out.print(message);
            String input = scanner.nextLine().trim();

            try {
                return Integer.parseInt(input);
            } catch (NumberFormatException e) {
                System.out.println("Invalid input! Please enter a valid number.");
            }
        }
    }

    // Reads a positive integer
    public static int readPositiveInt(String message) {
        while (true) {
            int number = readInt(message);

            if (number > 0) {
                return number;
            }

            System.out.println("Please enter a number greater than zero.");
        }
    }

    // Reads a double safely
    public static double readDouble(String message) {
        while (true) {
            System.out.print(message);
            String input = scanner.nextLine().trim().replace(',', '.');

            try {
                return Double.parseDouble(input);
            } catch (NumberFormatException e) {
                System.out.println("Invalid input! Please enter a valid decimal number.");
            }
        }
    }

    // Reads a yes/no answer
    public static boolean readYesNo(String message) {
        while (true) {
            String answer = readString(message).toLowerCase();

            if (answer.equals("yes") || answer.equals("y")) {
                return true;
            }

            if (answer.equals("no") || answer.equals("n")) {
                return false;
            }

            System.out.println("Please enter yes or no.");
        }
    }
}