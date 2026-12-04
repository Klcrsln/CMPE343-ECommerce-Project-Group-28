package util;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Scanner;

/**
 * Utility class for safe, validated console input reading.
 */
public final class InputHandler {

    private static final Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8);

    private InputHandler() {
    }

    private static String nextLineSafely() {
        if (!scanner.hasNextLine()) {
            System.out.println("\nInput stream closed. Exiting safely...");
            System.exit(0);
        }
        return scanner.nextLine().trim();
    }

    /**
     * Prompts the user and returns a trimmed line of text.
     *
     * @param message prompt text
     * @return trimmed user input
     */
    public static String readString(String message) {
        System.out.print(message);
        return nextLineSafely();
    }

    /**
     * Prompts until the user enters a valid integer.
     *
     * @param message prompt text
     * @return parsed integer
     */
    public static int readInt(String message) {
        while (true) {
            System.out.print(message);
            String input = nextLineSafely();

            try {
                return Integer.parseInt(input);
            } catch (NumberFormatException e) {
                ConsoleUI.error("Invalid input! Please enter a valid integer.");
            }
        }
    }

    /**
     * Prompts until the user enters an integer greater than zero.
     *
     * @param message prompt text
     * @return positive integer
     */
    public static int readPositiveInt(String message) {
        while (true) {
            int number = readInt(message);
            if (number > 0) {
                return number;
            }
            ConsoleUI.error("Please enter a number greater than zero.");
        }
    }

    /**
     * Prompts until the user enters a finite decimal number.
     *
     * @param message prompt text
     * @return parsed double
     */
    public static double readDouble(String message) {
        while (true) {
            System.out.print(message);
            String input = nextLineSafely().replace(',', '.');

            try {
                double value = Double.parseDouble(input);
                if (!Double.isNaN(value) && !Double.isInfinite(value)) {
                    return value;
                }
            } catch (NumberFormatException ignored) {
            }
            ConsoleUI.error("Invalid input! Please enter a valid decimal number.");
        }
    }

    /**
     * Prompts until the user answers yes/y or no/n (locale-independent).
     *
     * @param message prompt text
     * @return true for yes, false for no
     */
    public static boolean readYesNo(String message) {
        while (true) {
            String answer = readString(message).toLowerCase(Locale.ROOT);
            if (answer.equals("yes") || answer.equals("y")) {
                return true;
            }
            if (answer.equals("no") || answer.equals("n")) {
                return false;
            }
            ConsoleUI.error("Please enter yes or no.");
        }
    }
}
