package util;

import model.Coupon;

import java.util.List;

import static util.ConsoleUI.*;

/**
 * Flicker-free terminal animations for HepsiTrend: storefront splash screen,
 * checkout progress stepper, 5-card Lucky Coupon Wheel carousel and sign-off screen.
 */
public final class ConsoleAnimations {

    private static final String[] LOGO = {
            "██   ██ ███████ ██████  ███████ ██ ████████ ██████  ███████ ███   ██ ██████ ",
            "██   ██ ██      ██   ██ ██      ██    ██    ██   ██ ██      ████  ██ ██   ██",
            "███████ █████   ██████  ███████ ██    ██    ██████  █████   ██ ██ ██ ██   ██",
            "██   ██ ██      ██           ██ ██    ██    ██   ██ ██      ██  ████ ██   ██",
            "██   ██ ███████ ██      ███████ ██    ██    ██   ██ ███████ ██   ███ ██████ "
    };

    private static final Object TREE_LOCK = new Object();
    private static boolean treeArmedAfterMenu;
    private static boolean treeAnimatingAtPrompt;
    private static boolean treePresentAtPrompt;
    private static String treeInitialTermSize;
    private static int treeLeftMargin;
    private static int treeTick;
    private static Thread treeDaemon;

    private ConsoleAnimations() {
    }

    /**
     * Returns the 9-line framed New Year tree widget (24 visible columns wide) for the bottom-right corner,
     * advancing the twinkling ornament &amp; snow frame on each render.
     *
     * @return 9 formatted lines for the holiday corner card
     */
    public static String[] nextTreeCard() {
        return renderTreeCard(treeTick++);
    }

    /**
     * Returns the 9-line framed New Year tree widget (24 visible columns wide) for the given animation frame.
     *
     * @param frame animation frame index
     * @return 9 formatted lines for the holiday corner card
     */
    public static String[] renderTreeCard(int frame) {
        int inner = 22;
        String tag = "─ ✦ NEW YEAR ";
        String[] body = buildTreeInterior(frame, inner);
        String[] card = new String[9];
        card[0] = MUTED + "┌" + GREEN + BOLD + tag + RESET + MUTED + "─".repeat(inner - tag.length()) + "┐" + RESET;
        for (int i = 0; i < 7; i++) {
            card[i + 1] = MUTED + "│" + RESET + body[i] + MUTED + "│" + RESET;
        }
        card[8] = MUTED + "└" + "─".repeat(inner) + "┘" + RESET;
        return card;
    }

    /**
     * Marks that a bottom-right tree card was just rendered above the upcoming input prompt.
     */
    public static void armCornerTreeForNextPrompt() {
        synchronized (TREE_LOCK) {
            treeInitialTermSize = queryUnixTerminalSize();
            treeLeftMargin = ConsoleUI.getLeftMargin();
            treeArmedAfterMenu = true;
            treePresentAtPrompt = false;
            treeAnimatingAtPrompt = false;
        }
    }

    /**
     * Starts continuous live twinkling on the bottom-right tree while waiting at the menu prompt.
     */
    public static void startCornerTreeAtPrompt() {
        if (System.console() == null && !"1".equals(System.getenv("HEPSITREND_IN_TERMINAL"))) {
            return;
        }
        synchronized (TREE_LOCK) {
            if (!treeArmedAfterMenu) {
                return;
            }
            treeArmedAfterMenu = false;
            treePresentAtPrompt = true;
            if (!isWidthEnough(treeInitialTermSize)) {
                treeAnimatingAtPrompt = false;
                return;
            }
            treeAnimatingAtPrompt = true;
            ensureTreeDaemonStarted();
            TREE_LOCK.notifyAll();
        }
    }

    /**
     * Immediately halts live corner-tree redraws before new console output is printed.
     */
    public static void stopCornerTree() {
        synchronized (TREE_LOCK) {
            treeArmedAfterMenu = false;
            treePresentAtPrompt = false;
            treeAnimatingAtPrompt = false;
        }
    }

    /**
     * Temporarily pauses corner-tree redraws while the active page is replayed after a resize.
     *
     * @return true if a corner tree was present at the current prompt
     */
    static boolean pauseCornerTreeForResize() {
        synchronized (TREE_LOCK) {
            boolean present = treePresentAtPrompt;
            treeAnimatingAtPrompt = false;
            return present;
        }
    }

    /** Resumes corner-tree twinkling at the updated column offset after a resize replay. */
    static void resumeCornerTreeAfterResize() {
        if (System.console() == null && !"1".equals(System.getenv("HEPSITREND_IN_TERMINAL"))) {
            return;
        }
        synchronized (TREE_LOCK) {
            if (!treePresentAtPrompt) {
                return;
            }
            treeInitialTermSize = queryUnixTerminalSize();
            treeLeftMargin = ConsoleUI.getLeftMargin();
            if (!isWidthEnough(treeInitialTermSize)) {
                treeAnimatingAtPrompt = false;
                return;
            }
            treeAnimatingAtPrompt = true;
            ensureTreeDaemonStarted();
            TREE_LOCK.notifyAll();
        }
    }

    private static void ensureTreeDaemonStarted() {
        if (treeDaemon != null && treeDaemon.isAlive()) {
            return;
        }
        treeDaemon = new Thread(() -> {
            while (true) {
                try {
                    synchronized (TREE_LOCK) {
                        while (!treeAnimatingAtPrompt) {
                            TREE_LOCK.wait();
                        }
                    }
                    Thread.sleep(520);
                    String currentSize = queryUnixTerminalSize();
                    synchronized (TREE_LOCK) {
                        if (!treeAnimatingAtPrompt) {
                            continue;
                        }
                        if (treeInitialTermSize != null && !treeInitialTermSize.equals(currentSize)) {
                            // Window was resized since menu draw — halt to avoid ghost frames.
                            treeAnimatingAtPrompt = false;
                            continue;
                        }
                        treeTick++;
                        String[] rows = buildTreeInterior(treeTick, 22);
                        int treeCol = 102 + treeLeftMargin;
                        StringBuilder packet = new StringBuilder(512);
                        packet.append("\u001B7\u001B[?7l");
                        for (int i = 0; i < 7; i++) {
                            int up = 8 - i;
                            packet.append("\u001B8\u001B[").append(up).append("A\u001B[")
                                    .append(treeCol).append('G').append(rows[i]);
                        }
                        packet.append("\u001B[?7h\u001B8");
                        ConsoleUI.writeRaw(packet.toString());
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }, "hepsitrend-holiday-tree");
        treeDaemon.setDaemon(true);
        treeDaemon.start();
    }

    private static String queryUnixTerminalSize() {
        String os = System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT);
        if (os.contains("win")) {
            return null;
        }
        Process p = null;
        try {
            java.io.File tty = new java.io.File("/dev/tty");
            ProcessBuilder pb = new ProcessBuilder("stty", "size");
            pb.redirectInput(tty.canRead() ? ProcessBuilder.Redirect.from(tty) : ProcessBuilder.Redirect.INHERIT);
            pb.redirectError(ProcessBuilder.Redirect.DISCARD);
            p = pb.start();
            if (p.waitFor(150, java.util.concurrent.TimeUnit.MILLISECONDS) && p.exitValue() == 0) {
                byte[] out = p.getInputStream().readAllBytes();
                String text = new String(out, java.nio.charset.StandardCharsets.UTF_8).trim();
                return text.isEmpty() ? null : text;
            }
            return null;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        } catch (Exception e) {
            return null;
        } finally {
            if (p != null && p.isAlive()) {
                p.destroy();
            }
        }
    }

    private static boolean isWidthEnough(String size) {
        if (size == null) {
            return true;
        }
        String[] parts = size.split("\\s+");
        if (parts.length == 2) {
            try {
                return Integer.parseInt(parts[1]) >= PAGE_WIDTH;
            } catch (NumberFormatException ignored) {
            }
        }
        return true;
    }

    private static String[] buildTreeInterior(int f, int inner) {
        String[] palette = {RED + BOLD, YELLOW + BOLD, CYAN + BOLD, MAGENTA + BOLD, BRAND + BOLD};
        String c0 = palette[f % palette.length];
        String c1 = palette[(f + 1) % palette.length];
        String c2 = palette[(f + 2) % palette.length];
        String c3 = palette[(f + 3) % palette.length];
        String c4 = palette[(f + 4) % palette.length];

        String star = (f % 2 == 0) ? (YELLOW + BOLD + "★" + RESET) : (BRAND + BOLD + "✦" + RESET);
        String sA = (f % 3 == 0) ? (CYAN + "*" + RESET) : (MUTED + "·" + RESET);
        String sB = (f % 3 == 1) ? (CYAN + "*" + RESET) : (MUTED + "·" + RESET);
        String sC = (f % 3 == 2) ? (CYAN + "*" + RESET) : (MUTED + "·" + RESET);
        String gL = GREEN + BOLD + "/" + RESET;
        String gR = GREEN + BOLD + "\\" + RESET;

        return new String[]{
                center(sA + "      " + star + "      " + sB, inner),
                center("   " + sC + "  " + gL + c0 + "✦" + RESET + gR + "  " + sA + "   ", inner),
                center(" " + sB + "   " + gL + c1 + "●" + GREEN + " " + c2 + "✦" + RESET + gR + "   " + sC + " ", inner),
                center("  " + sA + " " + gL + c3 + "✦" + GREEN + " " + c0 + "*" + GREEN + " " + c4 + "●" + RESET + gR + " " + sB + "  ", inner),
                center(sC + "  " + gL + c2 + "●" + GREEN + " " + c4 + "♦" + GREEN + " " + c1 + "✦" + GREEN + " " + c3 + "●" + RESET + gR + "  " + sA, inner),
                center(" " + sB + gL + c0 + "*" + GREEN + " " + c3 + "✦" + GREEN + " " + c1 + "●" + GREEN + " " + c2 + "♦" + GREEN + " " + c4 + "*" + RESET + gR + sC + " ", inner),
                center(MUTED + "·   " + RESET + YELLOW + BOLD + "[███]" + RESET + MUTED + "   ·" + RESET, inner)
        };
    }

    /**
     * Plays a flicker-free storefront launch splash animation with a golden shimmer sweep
     * across the brand logo and a multi-stage initialization progress bar.
     */
    public static void playStartup() {
        int inner = 96;
        int totalCols = LOGO[0].length();
        ConsoleUI.setAnimationActive(true);
        clearScreen();
        hideCursor();
        System.out.print("\u001B[?7l");
        try {
            for (int step = 6; step <= totalCols + 14; step += 5) {
                recenterIfWidthChanged();
                cursorHome();
                int visible = Math.min(step, totalCols);
                int shimmerCenter = step - 6;
                drawSplashFrame(inner, visible, shimmerCenter, "Initializing storefront...",
                        Math.min(60, step * 60 / (totalCols + 14)));
                pause(32);
            }
            String[] stages = {
                    "Connecting to MySQL database...",
                    "Loading catalogue, deals & coupon wheel...",
                    "Storefront ready — Welcome to HepsiTrend!"
            };
            int[] percents = {75, 92, 100};
            for (int i = 0; i < stages.length; i++) {
                recenterIfWidthChanged();
                cursorHome();
                drawSplashFrame(inner, totalCols, -100, stages[i], percents[i]);
                pause(i == stages.length - 1 ? 320 : 160);
            }
        } finally {
            System.out.print("\u001B[?7h");
            showCursor();
            ConsoleUI.setAnimationActive(false);
        }
    }

    private static void drawSplashFrame(int inner, int visibleCols, int shimmerCenter, String status, int pct) {
        String padLeft = "             ";
        String heavy = "═".repeat(inner);
        System.out.println();
        System.out.println(padLeft + BRAND + "╔" + heavy + "╗" + RESET);
        System.out.println(padLeft + BRAND + "║" + RESET
                + splitRow("  " + BRAND + BOLD + "● ● ●" + RESET + MUTED + "   HEPSITREND" + RESET,
                GREEN + "● Secure Storefront  " + RESET, inner)
                + BRAND + "║" + RESET);
        System.out.println(padLeft + BRAND + "╠" + "─".repeat(inner) + "╣" + RESET);
        System.out.println(padLeft + BRAND + "║" + RESET + " ".repeat(inner) + BRAND + "║" + RESET);

        int logoPad = (inner - LOGO[0].length()) / 2;
        for (String logoLine : LOGO) {
            StringBuilder colored = new StringBuilder();
            int limit = Math.min(visibleCols, logoLine.length());
            for (int c = 0; c < limit; c++) {
                char ch = logoLine.charAt(c);
                if (ch == ' ') {
                    colored.append(' ');
                } else if (Math.abs(c - shimmerCenter) <= 4) {
                    colored.append(YELLOW).append(BOLD).append(ch).append(RESET);
                } else {
                    colored.append(BRAND).append(BOLD).append(ch).append(RESET);
                }
            }
            String paddedLogo = " ".repeat(logoPad) + colored + " ".repeat(Math.max(0, inner - logoPad - limit));
            System.out.println(padLeft + BRAND + "║" + RESET + paddedLogo + BRAND + "║" + RESET);
        }

        System.out.println(padLeft + BRAND + "║" + RESET + " ".repeat(inner) + BRAND + "║" + RESET);
        System.out.println(padLeft + BRAND + "║" + RESET
                + center(CYAN + BOLD + "✦  SHOP  •  SAVE  •  SPIN THE WHEEL  •  CASH ON DELIVERY  ✦" + RESET, inner)
                + BRAND + "║" + RESET);
        System.out.println(padLeft + BRAND + "║" + RESET + " ".repeat(inner) + BRAND + "║" + RESET);

        int barWidth = 44;
        int filled = barWidth * pct / 100;
        String bar = (pct == 100 ? GREEN : BRAND) + "█".repeat(filled)
                + MUTED + "░".repeat(barWidth - filled) + RESET
                + "  " + BOLD + String.format("%3d%%", pct) + RESET;
        System.out.println(padLeft + BRAND + "║" + RESET + center(bar, inner) + BRAND + "║" + RESET);
        System.out.println(padLeft + BRAND + "║" + RESET + center(MUTED + status + RESET, inner) + BRAND + "║" + RESET);
        System.out.println(padLeft + BRAND + "║" + RESET + " ".repeat(inner) + BRAND + "║" + RESET);
        System.out.println(padLeft + BRAND + "╚" + heavy + "╝" + RESET);
        System.out.flush();
    }

    /**
     * Plays a 3-stage e-commerce order checkout stepper animation before displaying the receipt.
     */
    public static void playOrderProcessing() {
        String[] steps = {"Verifying Stock", "Applying Discounts", "Confirming COD Order"};
        String[] spinners = {"◐", "◓", "◑", "◒"};
        System.out.println();
        hideCursor();
        System.out.print("\u001B[?7l");
        try {
            for (int stage = 0; stage < steps.length; stage++) {
                for (int tick = 0; tick < 4; tick++) {
                    StringBuilder line = new StringBuilder("\r  ");
                    for (int s = 0; s < steps.length; s++) {
                        if (s > 0) {
                            line.append(MUTED).append("  ───▶  ").append(RESET);
                        }
                        if (s < stage) {
                            line.append(GREEN).append(BOLD).append("[✓] ").append(steps[s]).append(RESET);
                        } else if (s == stage) {
                            line.append(BRAND).append(BOLD).append("[").append(spinners[tick]).append("] ")
                                    .append(steps[s]).append(RESET);
                        } else {
                            line.append(MUTED).append("[ ] ").append(steps[s]).append(RESET);
                        }
                    }
                    System.out.print(fit(line.toString(), PAGE_WIDTH));
                    System.out.flush();
                    pause(65);
                }
            }
            StringBuilder done = new StringBuilder("\r  ");
            for (int s = 0; s < steps.length; s++) {
                if (s > 0) {
                    done.append(GREEN).append("  ───▶  ").append(RESET);
                }
                done.append(GREEN).append(BOLD).append("[✓] ").append(steps[s]).append(RESET);
            }
            System.out.println(fit(done.toString(), PAGE_WIDTH));
            pause(180);
        } finally {
            System.out.print("\u001B[?7h");
            showCursor();
        }
    }

    /**
     * Animates the Lucky Coupon Wheel as a 5-card sliding carousel with smooth cubic deceleration.
     *
     * @param prizes wheel coupons in wheel order
     * @param winnerIndex index of the winning prize
     */
    public static void playWheel(List<Coupon> prizes, int winnerIndex) {
        if (prizes == null || prizes.isEmpty()) {
            return;
        }
        int n = prizes.size();
        int totalSteps = Math.max(n * 4, 20) + winnerIndex;
        int startIndex = (winnerIndex - totalSteps % n + n * 10) % n;

        System.out.println();
        hideCursor();
        System.out.print("\u001B[?7l");
        boolean firstFrame = true;
        try {
            for (int step = 0; step <= totalSteps; step++) {
                int centerIdx = (startIndex + step) % n;
                boolean finished = (step == totalSteps);
                if (!firstFrame) {
                    System.out.print("\u001B[9A");
                }
                firstFrame = false;
                drawWheelCarousel(prizes, centerIdx, finished);

                double progress = (double) step / totalSteps;
                int delay = (int) (38 + Math.pow(progress, 3.2) * 290);
                pause(finished ? 350 : delay);
            }
        } finally {
            System.out.print("\u001B[?7h");
            showCursor();
        }
    }

    private static void drawWheelCarousel(List<Coupon> prizes, int centerIdx, boolean finished) {
        int n = prizes.size();
        int inner = 104;
        String borderCol = finished ? GREEN : BRAND;
        String pointerColor = finished ? GREEN + BOLD : YELLOW + BOLD;

        Coupon cM2 = prizes.get((centerIdx - 2 + n * 4) % n);
        Coupon cM1 = prizes.get((centerIdx - 1 + n * 4) % n);
        Coupon c0 = prizes.get(centerIdx);
        Coupon cP1 = prizes.get((centerIdx + 1) % n);
        Coupon cP2 = prizes.get((centerIdx + 2) % n);

        String titleText = finished ? "✦  CONGRATULATIONS — WINNER LOCKED!  ✦" : "✦  SPINNING HEPSITREND LUCKY WHEEL...  ✦";
        String wheelPad = "         ";

        System.out.println(wheelPad + borderCol + "╔" + "═".repeat(inner) + "╗" + RESET);
        System.out.println(wheelPad + borderCol + "║" + RESET + center(borderCol + BOLD + titleText + RESET, inner) + borderCol + "║" + RESET);
        System.out.println(wheelPad + borderCol + "║" + RESET + center(pointerColor + "▼▼▼" + RESET, inner) + borderCol + "║" + RESET);

        String topCards = "     "
                + MUTED + "┌──────────────┐  ┌──────────────┐  " + RESET
                + pointerColor + "╔════════════════════╗" + RESET
                + MUTED + "  ┌──────────────┐  ┌──────────────┐" + RESET + "     ";
        String codeRow = "     "
                + MUTED + "│" + center(cM2.getCode(), 14) + "│  │" + center(cM1.getCode(), 14) + "│  " + RESET
                + pointerColor + "║" + RESET + center((finished ? GREEN : BRAND) + BOLD + "★ " + c0.getCode() + " ★" + RESET, 20) + pointerColor + "║" + RESET
                + MUTED + "  │" + center(cP1.getCode(), 14) + "│  │" + center(cP2.getCode(), 14) + "│" + RESET + "     ";
        String discRow = "     "
                + MUTED + "│" + center(cM2.getDiscountLabel() + " OFF", 14) + "│  │" + center(cM1.getDiscountLabel() + " OFF", 14) + "│  " + RESET
                + pointerColor + "║" + RESET + center(GREEN + BOLD + c0.getDiscountLabel() + " OFF" + RESET, 20) + pointerColor + "║" + RESET
                + MUTED + "  │" + center(cP1.getDiscountLabel() + " OFF", 14) + "│  │" + center(cP2.getDiscountLabel() + " OFF", 14) + "│" + RESET + "     ";
        String botCards = "     "
                + MUTED + "└──────────────┘  └──────────────┘  " + RESET
                + pointerColor + "╚════════════════════╝" + RESET
                + MUTED + "  └──────────────┘  └──────────────┘" + RESET + "     ";

        System.out.println(wheelPad + borderCol + "║" + RESET + fit(topCards, inner) + borderCol + "║" + RESET);
        System.out.println(wheelPad + borderCol + "║" + RESET + fit(codeRow, inner) + borderCol + "║" + RESET);
        System.out.println(wheelPad + borderCol + "║" + RESET + fit(discRow, inner) + borderCol + "║" + RESET);
        System.out.println(wheelPad + borderCol + "║" + RESET + fit(botCards, inner) + borderCol + "║" + RESET);
        System.out.println(wheelPad + borderCol + "║" + RESET + center(pointerColor + "▲▲▲" + RESET, inner) + borderCol + "║" + RESET);
        System.out.println(wheelPad + borderCol + "╚" + "═".repeat(inner) + "╝" + RESET);
        System.out.flush();
    }

    /**
     * Plays the storefront sign-off animation when exiting the application.
     */
    public static void playShutdown() {
        ConsoleUI.setAnimationActive(true);
        clearScreen();
        int inner = 76;
        String pad = "                       ";
        hideCursor();
        System.out.print("\u001B[?7l");
        try {
            for (int i = 0; i <= 24; i++) {
                recenterIfWidthChanged();
                cursorHome();
                System.out.println("\n\n");
                System.out.println(pad + BRAND + "╔" + "═".repeat(inner) + "╗" + RESET);
                System.out.println(pad + BRAND + "║" + RESET + " ".repeat(inner) + BRAND + "║" + RESET);
                System.out.println(pad + BRAND + "║" + RESET
                        + center(BRAND + BOLD + "✦  THANK YOU FOR VISITING HEPSITREND  ✦" + RESET, inner)
                        + BRAND + "║" + RESET);
                System.out.println(pad + BRAND + "║" + RESET
                        + center(MUTED + "Closing secure storefront session..." + RESET, inner)
                        + BRAND + "║" + RESET);
                System.out.println(pad + BRAND + "║" + RESET + " ".repeat(inner) + BRAND + "║" + RESET);
                String bar = GREEN + "█".repeat(i) + MUTED + "░".repeat(24 - i) + RESET
                        + "  " + BOLD + (i * 100 / 24) + "%" + RESET;
                System.out.println(pad + BRAND + "║" + RESET + center(bar, inner) + BRAND + "║" + RESET);
                System.out.println(pad + BRAND + "║" + RESET + " ".repeat(inner) + BRAND + "║" + RESET);
                System.out.println(pad + BRAND + "║" + RESET
                        + center(CYAN + "See you again soon at HepsiTrend!" + RESET, inner)
                        + BRAND + "║" + RESET);
                System.out.println(pad + BRAND + "║" + RESET + " ".repeat(inner) + BRAND + "║" + RESET);
                System.out.println(pad + BRAND + "╚" + "═".repeat(inner) + "╝" + RESET);
                System.out.flush();
                pause(28);
            }
            System.out.println();
            HolidayFarewell.play();
        } finally {
            System.out.print("\u001B[?7h");
            showCursor();
            ConsoleUI.setAnimationActive(false);
        }
    }

    private static void recenterIfWidthChanged() {
        int previous = ConsoleUI.getLeftMargin();
        if (ConsoleUI.refreshLeftMargin() != previous) {
            System.out.print("\u001B[H\u001B[2J\u001B[3J");
        }
    }

    private static void cursorHome() {
        System.out.print("\u001B[H");
    }

    private static void hideCursor() {
        System.out.print("\u001B[?25l");
        System.out.flush();
    }

    private static void showCursor() {
        System.out.print("\u001B[?25h");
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
