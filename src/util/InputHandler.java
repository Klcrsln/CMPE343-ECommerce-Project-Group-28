package util;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Scanner;

/**
 * Utility class for safe, validated and styled console input reading.
 */
public final class InputHandler {

    private static final Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8);

    private InputHandler() {
    }

    private static String nextLineSafely() {
        try {
            if (!scanner.hasNextLine()) {
                ConsoleAnimations.stopCornerTree();
                System.out.println("\nInput stream closed. Exiting safely...");
                System.exit(0);
            }
            return scanner.nextLine().trim();
        } finally {
            ConsoleAnimations.stopCornerTree();
        }
    }

    private static void printPrompt(String message) {
        System.out.print("  " + ConsoleUI.BRAND + ConsoleUI.BOLD + "❯ " + ConsoleUI.RESET + message);
        System.out.flush();
        ConsoleAnimations.startCornerTreeAtPrompt();
    }

    /**
     * Prompts the user and returns a trimmed line of text.
     *
     * @param message prompt text
     * @return trimmed user input
     */
    public static String readString(String message) {
        printPrompt(message);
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
            printPrompt(message);
            String input = nextLineSafely();

            try {
                return Integer.parseInt(input);
            } catch (NumberFormatException e) {
                ConsoleUI.error("Invalid input! Please enter a valid number.");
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
            printPrompt(message);
            String input = nextLineSafely().replace(',', '.');

            try {
                double value = Double.parseDouble(input);
                if (!Double.isNaN(value) && !Double.isInfinite(value)) {
                    return value;
                }
            } catch (NumberFormatException ignored) {
            }
            ConsoleUI.error("Invalid input! Please enter a valid decimal number (e.g. 149.90).");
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
            if (answer.equals("yes") || answer.equals("y") || answer.equals("evet") || answer.equals("e")) {
                return true;
            }
            if (answer.equals("no") || answer.equals("n") || answer.equals("hayir") || answer.equals("hayır") || answer.equals("h")) {
                return false;
            }
            ConsoleUI.error("Please enter 'y' (yes) or 'n' (no).");
        }
    }

    /**
     * Pauses on a read-only page until the user presses Enter, keeping the website layout visible.
     */
    public static void waitForEnter() {
        waitForEnter("Press [Enter] to return...");
    }

    /**
     * Pauses until the user presses Enter with a custom footer prompt.
     *
     * @param label footer prompt message
     */
    public static void waitForEnter(String label) {
        ConsoleUI.clearToast();
        System.out.println();
        System.out.print("  " + ConsoleUI.MUTED + "↵ " + label + " " + ConsoleUI.RESET);
        nextLineSafely();
    }
}
