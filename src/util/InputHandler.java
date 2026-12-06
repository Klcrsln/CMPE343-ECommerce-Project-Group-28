package util;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Scanner;
import java.util.regex.Pattern;

/**
 * Utility class for safe, validated and styled console input reading.
 */
public final class InputHandler {

    private static final Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8);
    private static final Pattern STRICT_INT = Pattern.compile("^(0|-?[1-9][0-9]*)$");
    private static final Pattern STRICT_DECIMAL = Pattern.compile("^-?(0|[1-9][0-9]*)(\\.[0-9]+)?$");
    private static final Pattern ANSI_ESCAPE = Pattern.compile("\u001B\\[[0-9;?]*[a-zA-Z]|\u001B.");

    private InputHandler() {
    }

    private static String nextLineSafely() {
        try {
            if (!scanner.hasNextLine()) {
                ConsoleAnimations.stopCornerTree();
                System.out.println("\nInput stream closed. Exiting safely...");
                System.exit(0);
            }
            return sanitizeInput(scanner.nextLine());
        } finally {
            ConsoleAnimations.stopCornerTree();
            ConsoleUI.markLineStart();
        }
    }

    private static String sanitizeInput(String raw) {
        if (raw == null || raw.isEmpty()) {
            return "";
        }
        String withoutAnsi = ANSI_ESCAPE.matcher(raw).replaceAll("");
        StringBuilder sb = new StringBuilder(withoutAnsi.length());
        for (int i = 0; i < withoutAnsi.length(); i++) {
            char ch = withoutAnsi.charAt(i);
            if (ch == '\t') {
                sb.append(' ');
            } else if (ch >= 0x20 && ch != 0x7F) {
                sb.append(ch);
            }
        }
        return sb.toString().trim();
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

            if (!STRICT_INT.matcher(input).matches()) {
                ConsoleUI.error("Invalid input! Please enter a valid integer (no leading zeros like 00).");
                continue;
            }
            try {
                return Integer.parseInt(input);
            } catch (NumberFormatException e) {
                ConsoleUI.error("Invalid input! Number is out of range.");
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

            if (!STRICT_DECIMAL.matcher(input).matches()) {
                ConsoleUI.error("Invalid input! Please enter a valid decimal number (e.g. 149.90).");
                continue;
            }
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
     * Checks whether a string is a strictly formatted integer without leading zeros (e.g. rejects {@code 0000}).
     *
     * @param input raw string
     * @return true if strictly valid integer syntax
     */
    public static boolean isStrictInt(String input) {
        return input != null && STRICT_INT.matcher(input).matches();
    }

    /**
     * Checks whether a string is a strictly formatted decimal without redundant leading zeros.
     *
     * @param input normalized string using '.' as decimal separator
     * @return true if strictly valid decimal syntax
     */
    public static boolean isStrictDecimal(String input) {
        return input != null && STRICT_DECIMAL.matcher(input).matches();
    }

    /**
     * Prompts until the user answers yes/y or no/n (locale-independent).
     *
     * @param message prompt text
     * @return true for yes, false for no
     */
    public static boolean readYesNo(String message) {
        while (true) {
            String answer = readString(message).toLowerCase(Locale.ROOT).replace("i\u0307", "i");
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
