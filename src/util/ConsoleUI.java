package util;

import model.User;

import java.util.List;

/**
 * Console helpers: colors, boxed menu headers showing the signed-in user's name, tables and ASCII animations.
 */
public final class ConsoleUI {

    /** ANSI reset. */
    public static final String RESET = "\u001B[0m";
    /** ANSI bold. */
    public static final String BOLD = "\u001B[1m";
    /** ANSI cyan. */
    public static final String CYAN = "\u001B[36m";
    /** ANSI yellow. */
    public static final String YELLOW = "\u001B[33m";
    /** ANSI green. */
    public static final String GREEN = "\u001B[32m";
    /** ANSI red. */
    public static final String RED = "\u001B[31m";
    /** ANSI magenta. */
    public static final String MAGENTA = "\u001B[35m";

    private static final int BOX_WIDTH = 50;

    private static final String[] LOGO = {
            "█   █ █████ ████  █████ █████ █████ ████  █████ █   █ ████ ",
            "█   █ █     █   █ █       █     █   █   █ █     ██  █ █   █",
            "█████ ████  ████  █████   █     █   ████  ████  █ █ █ █   █",
            "█   █ █     █         █   █     █   █  █  █     █  ██ █   █",
            "█   █ █████ █     █████ █████   █   █   █ █████ █   █ ████ "
    };

    private static User currentUser;

    private ConsoleUI() {
    }

    /**
     * Sets the user whose name is shown at the top of every menu.
     *
     * @param user signed-in user or null after logout
     */
    public static void setCurrentUser(User user) {
        currentUser = user;
    }

    /**
     * Prints a boxed menu title; when someone is signed in, their name and surname are shown inside the header.
     *
     * @param title menu title
     */
    public static void title(String title) {
        String border = "═".repeat(BOX_WIDTH);
        System.out.println();
        System.out.println(CYAN + "╔" + border + "╗" + RESET);
        System.out.println(CYAN + "║  " + BOLD + fit(title, BOX_WIDTH - 2) + RESET + CYAN + "║" + RESET);
        if (currentUser != null) {
            String userInfo = currentUser.getName() + " " + currentUser.getSurname()
                    + " [" + currentUser.getRole() + "]";
            System.out.println(CYAN + "║  " + MAGENTA + fit(userInfo, BOX_WIDTH - 2) + CYAN + "║" + RESET);
        }
        System.out.println(CYAN + "╚" + border + "╝" + RESET);
    }

    /**
     * Prints a formatted menu option. Option 0 is separated with a divider line.
     *
     * @param number option number
     * @param label option text
     */
    public static void menuOption(int number, String label) {
        if (number == 0) {
            System.out.println("  " + "─".repeat(BOX_WIDTH - 2));
            System.out.println("  " + RED + "[0]" + RESET + " " + label);
            System.out.println();
        } else {
            System.out.println("  " + YELLOW + "[" + number + "]" + RESET + " " + label);
        }
    }

    /**
     * Prints an error message in red.
     *
     * @param message the message
     */
    public static void error(String message) {
        System.out.println(RED + "✖ " + message + RESET);
    }

    /**
     * Prints a success message in green.
     *
     * @param message the message
     */
    public static void success(String message) {
        System.out.println(GREEN + "✔ " + message + RESET);
    }

    /**
     * Truncates or pads text to a fixed column width.
     *
     * @param text text
     * @param width column width
     * @return fitted text
     */
    public static String fit(String text, int width) {
        if (text == null) {
            text = "";
        }
        if (text.length() > width) {
            return text.substring(0, width - 1) + "…";
        }
        StringBuilder sb = new StringBuilder(text);
        while (sb.length() < width) {
            sb.append(' ');
        }
        return sb.toString();
    }

    /**
     * Plays the startup ASCII animation: writes HEPSITREND from left to right, pauses,
     * then erases the letters one by one.
     */
    public static void playStartup() {
        int letterCount = 10;
        int letterWidth = 6;

        // Reveal left to right
        for (int i = 1; i <= letterCount; i++) {
            drawLogo(Math.min(i * letterWidth, LOGO[0].length()));
            pause(130);
        }

        System.out.println(YELLOW + "\n            ✦ SHOP • SAVE • ENJOY ✦" + RESET);
        pause(650);

        // Erase one letter at a time
        for (int i = letterCount - 1; i >= 0; i--) {
            drawLogo(i * letterWidth);
            pause(100);
        }

        clearScreen();
        System.out.println(CYAN + BOLD + "  ✦ WELCOME TO HEPSITREND ✦" + RESET);
    }

    private static void drawLogo(int visibleChars) {
        clearScreen();
        System.out.println();
        for (String line : LOGO) {
            System.out.println("  " + CYAN + BOLD + line.substring(0, visibleChars) + RESET);
        }
    }

    /** Plays the shutdown ASCII animation. */
    public static void playShutdown() {
        String[] frames = {"(^_^)/  Goodbye!", "(^_^)   Goodbye!", "(^_^)/  See you soon!", "(-_-)   zzz..."};
        for (String frame : frames) {
            System.out.print("\r" + YELLOW + "   " + fit(frame, 24) + RESET);
            pause(350);
        }
        System.out.println();
        loadingBar("Closing", 20);
        System.out.println(CYAN + "\n   Thank you for visiting HepsiTrend!\n" + RESET);
    }

    /**
     * Animates the coupon wheel: a pointer runs over the prizes, slows down and stops on the winner.
     *
     * @param labels prize labels in wheel order
     * @param winnerIndex index of the prize that was won
     */
    public static void playWheel(List<String> labels, int winnerIndex) {
        int n = labels.size();
        int lastStep = n * 3 + winnerIndex;
        for (int step = 0; step <= lastStep; step++) {
            int current = step % n;
            StringBuilder line = new StringBuilder("\r   ");
            for (int i = 0; i < n; i++) {
                if (i == current) {
                    line.append(YELLOW).append("▶ ").append(labels.get(i)).append(" ◀").append(RESET);
                } else {
                    line.append("  ").append(labels.get(i)).append("  ");
                }
                line.append("  ");
            }
            System.out.print(line);
            int stepsLeft = lastStep - step;
            pause(stepsLeft < n ? 100 + (n - stepsLeft) * 90 : 60);
        }
        System.out.println();
    }

    private static void loadingBar(String label, int width) {
        for (int i = 0; i <= width; i++) {
            System.out.print("\r" + GREEN + "   " + label + " [" + "█".repeat(i) + "░".repeat(width - i)
                    + "] " + (i * 100 / width) + "%" + RESET);
            pause(40);
        }
        System.out.println();
    }

    private static void clearScreen() {
        System.out.print("\u001B[H\u001B[2J");
        System.out.flush();
    }

    private static void pause(int millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
