package util;

import database.DatabaseConnection;
import model.User;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Terminal Website UI (TUI) framework for HepsiTrend: renders the persistent top navigation bar,
 * breadcrumbs, toast notifications, 2-column action cards, status badges and progress meters.
 */
public final class ConsoleUI {

    /** ANSI reset. */
    public static final String RESET = "\u001B[0m";
    /** ANSI bold. */
    public static final String BOLD = "\u001B[1m";
    /** Brand primary orange (readable on both dark and light terminals). */
    public static final String BRAND = "\u001B[38;5;208m";
    /** Crisp teal/cyan accent. */
    public static final String CYAN = "\u001B[38;5;37m";
    /** Warm gold/amber accent. */
    public static final String YELLOW = "\u001B[38;5;172m";
    /** Emerald green. */
    public static final String GREEN = "\u001B[38;5;34m";
    /** Crimson red. */
    public static final String RED = "\u001B[38;5;196m";
    /** Royal purple. */
    public static final String MAGENTA = "\u001B[38;5;135m";
    /** Neutral slate gray for borders and hints. */
    public static final String MUTED = "\u001B[38;5;244m";
    /** Accent blue for URLs and links. */
    public static final String BLUE = "\u001B[38;5;33m";

    /** Standard full-page viewport width. */
    public static final int PAGE_WIDTH = 124;

    private static final Pattern ANSI_PATTERN = Pattern.compile("\u001B\\[[0-9;?]*[a-zA-Z]");
    private static final long TOAST_TTL_MILLIS = 5000L;

    private static User currentUser;
    private static String pendingToastMessage;
    private static String pendingToastColor;
    private static String pendingToastIcon;
    private static long pendingToastTimestamp;

    private ConsoleUI() {
    }

    /**
     * Sets the signed-in user shown in the top navigation bar, or {@code null} after logout.
     *
     * @param user signed-in user or {@code null}
     */
    public static void setCurrentUser(User user) { currentUser = user; }

    /**
     * Returns the visible character length of {@code text}, ignoring ANSI escape codes.
     *
     * @param text string possibly containing ANSI codes
     * @return visible character count
     */
    public static int visibleLength(String text) {
        return (text == null || text.isEmpty()) ? 0 : ANSI_PATTERN.matcher(text).replaceAll("").length();
    }

    /**
     * Truncates or right-pads text to a fixed visible column width (ANSI-safe).
     *
     * @param text text to format
     * @param width target column width
     * @return formatted string
     */
    public static String fit(String text, int width) {
        if (width <= 0) return "";
        String t = text == null ? "" : text;
        String plain = ANSI_PATTERN.matcher(t).replaceAll("");
        return plain.length() > width ? (width == 1 ? "…" : safePrefix(plain, width - 1) + "…") : t + " ".repeat(width - plain.length());
    }

    /**
     * Left-pads text to align numbers and prices cleanly to the right.
     *
     * @param text text to align
     * @param width target column width
     * @return right-aligned string
     */
    public static String fitRight(String text, int width) {
        if (width <= 0) return "";
        String t = text == null ? "" : text;
        String plain = ANSI_PATTERN.matcher(t).replaceAll("");
        return plain.length() > width ? (width == 1 ? "…" : safePrefix(plain, width - 1) + "…") : " ".repeat(width - plain.length()) + t;
    }

    private static String safePrefix(String plain, int maxChars) {
        if (maxChars <= 0 || plain.isEmpty()) return "";
        int end = Math.min(maxChars, plain.length());
        if (end < plain.length() && end > 0 && Character.isHighSurrogate(plain.charAt(end - 1))) {
            return plain.substring(0, end - 1) + " ";
        }
        return plain.substring(0, end);
    }

    /**
     * Centers text within a fixed visible column width.
     *
     * @param text text to center
     * @param width target column width
     * @return centered string
     */
    public static String center(String text, int width) {
        String t = text == null ? "" : text;
        int len = visibleLength(t);
        if (len >= width) return fit(t, width);
        int left = (width - len) / 2;
        return " ".repeat(left) + t + " ".repeat(width - len - left);
    }

    /**
     * Formats a single line with left-aligned and right-aligned segments spanning {@code width} columns.
     *
     * @param left left content
     * @param right right content
     * @param width total inner width
     * @return aligned single-line row
     */
    public static String splitRow(String left, String right, int width) {
        if (width <= 0) return "";
        int rightLen = visibleLength(right);
        if (rightLen >= width - 2) {
            right = fit(right, Math.max(1, width / 2));
            rightLen = visibleLength(right);
        }
        int leftLen = visibleLength(left);
        if (leftLen + rightLen + 2 > width) {
            left = fit(left, Math.max(1, width - rightLen - 2));
            leftLen = visibleLength(left);
        }
        return left + " ".repeat(Math.max(1, width - leftLen - rightLen)) + right;
    }

    /**
     * Clears the screen and renders the persistent website header (brand bar, live cart/spin badges,
     * breadcrumb bar and any fresh flash notification).
     *
     * @param pageTitle active page title
     * @param breadcrumb breadcrumb path separated by {@code " > "}
     */
    public static void page(String pageTitle, String breadcrumb) {
        clearScreen();
        int inner = PAGE_WIDTH - 2;
        String brandLeft = "  " + BRAND + BOLD + "✦ HEPSITREND" + RESET
                + MUTED + "  │  Online Marketplace" + RESET;

        String sessionRight;
        if (currentUser != null) {
            int[] badges = fetchLiveBadges(currentUser.getUserId());
            String cartBadge = (badges[0] > 0 ? BRAND + BOLD : MUTED) + "Cart [" + badges[0] + "]" + RESET;
            String spinBadge = (badges[1] > 0 ? GREEN + BOLD : MUTED) + "Spins [" + badges[1] + "]" + RESET;
            String rawFull = currentUser.getFullName();
            String shownName = rawFull.length() > 28 ? safePrefix(rawFull, 27) + "…" : rawFull;
            sessionRight = GREEN + "● " + RESET + BOLD + shownName + RESET
                    + " " + roleBadge(currentUser.getRole().name())
                    + MUTED + "  │  " + RESET + cartBadge + MUTED + "  │  " + RESET + spinBadge + "  ";
        } else {
            sessionRight = MUTED + "○ Guest Session  │  " + RESET + GREEN + "Cash on Delivery" + RESET
                    + MUTED + "  │  " + RESET + BRAND + "5% First-Order Gift  " + RESET;
        }

        System.out.println(BRAND + "╔" + "═".repeat(inner) + "╗" + RESET);
        System.out.println(BRAND + "║" + RESET + splitRow(brandLeft, sessionRight, inner) + BRAND + "║" + RESET);
        System.out.println(BRAND + "╠" + "─".repeat(inner) + "╣" + RESET);
        System.out.println(BRAND + "║" + RESET
                + splitRow("  " + formatBreadcrumb(breadcrumb), BRAND + BOLD + "▸ " + pageTitle.toUpperCase(Locale.ROOT) + "  " + RESET, inner)
                + BRAND + "║" + RESET);
        System.out.println(BRAND + "╚" + "═".repeat(inner) + "╝" + RESET);
        renderPendingToastIfFresh();
    }

    /**
     * Backward-compatible page title helper.
     *
     * @param title page title
     */
    public static void title(String title) {
        page(title, currentUser == null ? "Home > " + title : "Home > Storefront > " + title);
    }

    /**
     * Prints a styled section divider across the page.
     *
     * @param heading section heading text
     */
    public static void section(String heading) {
        String label = " ✦ " + heading.toUpperCase(Locale.ROOT) + " ";
        System.out.println();
        System.out.println(MUTED + "──" + RESET + CYAN + BOLD + label + RESET
                + MUTED + "─".repeat(Math.max(4, PAGE_WIDTH - label.length() - 4)) + RESET);
    }

    /**
     * Prints a full-width informational or promotional banner strip.
     *
     * @param text banner text
     */
    public static void banner(String text) {
        int inner = PAGE_WIDTH - 2;
        System.out.println(MUTED + "┌" + "─".repeat(inner) + "┐" + RESET);
        System.out.println(MUTED + "│" + RESET + center(text, inner) + MUTED + "│" + RESET);
        System.out.println(MUTED + "└" + "─".repeat(inner) + "┘" + RESET);
    }

    /**
     * Renders menu choices as a two-column website navigation card paired with the animated
     * bottom-right New Year tree widget.
     *
     * @param heading navigation card title
     * @param options 1-based ordered option labels
     * @param zeroLabel label for option {@code [0]}
     */
    public static void menuGrid(String heading, List<String> options, String zeroLabel) {
        ConsoleAnimations.stopCornerTree();
        int treeWidth = 24;
        int gap = 2;
        int navWidth = PAGE_WIDTH - treeWidth - gap;
        int inner = navWidth - 2;
        int colWidth = (inner - 6) / 2;
        String headerTag = "─ " + heading.toUpperCase(Locale.ROOT) + " ";

        String[] treeLines = ConsoleAnimations.nextTreeCard();
        int optionRows = (options.size() + 1) / 2;
        boolean hasZero = zeroLabel != null && !zeroLabel.isEmpty();
        int baseNavRows = 1 + optionRows + (hasZero ? 2 : 0) + 1;
        int padRows = Math.max(0, treeLines.length - baseNavRows);

        List<String> navLines = new ArrayList<>();
        navLines.add(MUTED + "┌─" + CYAN + BOLD + headerTag + RESET
                + MUTED + "─".repeat(Math.max(2, inner - headerTag.length() - 1)) + "┐" + RESET);
        for (int i = 0; i < options.size(); i += 2) {
            String leftCell = formatActionButton(i + 1, options.get(i), colWidth);
            String rightCell = (i + 1 < options.size())
                    ? formatActionButton(i + 2, options.get(i + 1), colWidth) : " ".repeat(colWidth);
            navLines.add(MUTED + "│" + RESET + fit("  " + leftCell + "  " + rightCell + "  ", inner) + MUTED + "│" + RESET);
        }
        for (int p = 0; p < padRows; p++) {
            navLines.add(MUTED + "│" + RESET + " ".repeat(inner) + MUTED + "│" + RESET);
        }
        if (hasZero) {
            navLines.add(MUTED + "├" + "─".repeat(inner) + "┤" + RESET);
            navLines.add(MUTED + "│" + RESET
                    + fit("  " + RED + BOLD + "[0]" + RESET + " " + MUTED + "← " + RESET + zeroLabel, inner)
                    + MUTED + "│" + RESET);
        }
        navLines.add(MUTED + "└" + "─".repeat(inner) + "┘" + RESET);

        int totalRows = Math.max(navLines.size(), treeLines.length);
        int treeTopOffset = totalRows - treeLines.length;

        System.out.println();
        for (int r = 0; r < totalRows; r++) {
            String leftPart = r < navLines.size() ? navLines.get(r) : " ".repeat(navWidth);
            String rightPart = r >= treeTopOffset ? treeLines[r - treeTopOffset] : " ".repeat(treeWidth);
            System.out.println(leftPart + " ".repeat(gap) + rightPart);
        }
        ConsoleAnimations.armCornerTreeForNextPrompt();
    }

    /**
     * Prints a single formatted menu option for compact inline pickers.
     *
     * @param number option number
     * @param label option label
     */
    public static void menuOption(int number, String label) {
        if (number == 0) {
            System.out.println("  " + MUTED + "─".repeat(48) + RESET);
            System.out.println("  " + RED + BOLD + "[0]" + RESET + " ← " + label + "\n");
        } else {
            System.out.println("  " + BRAND + BOLD + "[" + number + "]" + RESET + " ▸ " + label);
        }
    }

    /**
     * Prints a centered website empty-state card when a list or cart has no items.
     *
     * @param headline primary empty-state message
     * @param hint secondary helper hint
     */
    public static void emptyState(String headline, String hint) {
        int inner = PAGE_WIDTH - 2;
        System.out.println(MUTED + "┌" + "─".repeat(inner) + "┐" + RESET);
        System.out.println(MUTED + "│" + RESET + " ".repeat(inner) + MUTED + "│" + RESET);
        System.out.println(MUTED + "│" + RESET + center(YELLOW + BOLD + "○  " + headline + RESET, inner) + MUTED + "│" + RESET);
        if (hint != null && !hint.isEmpty()) {
            System.out.println(MUTED + "│" + RESET + center(MUTED + hint + RESET, inner) + MUTED + "│" + RESET);
        }
        System.out.println(MUTED + "│" + RESET + " ".repeat(inner) + MUTED + "│" + RESET);
        System.out.println(MUTED + "└" + "─".repeat(inner) + "┘" + RESET);
    }

    /**
     * Prints an error message and queues a brief flash toast for immediate page refreshes.
     *
     * @param message error text
     */
    public static void error(String message) { ConsoleAnimations.stopCornerTree(); recordToast(message, RED, "✖"); System.out.println("  " + RED + BOLD + "✖ " + message + RESET); }

    /**
     * Prints a success message and queues a brief flash toast for immediate page refreshes.
     *
     * @param message success text
     */
    public static void success(String message) { ConsoleAnimations.stopCornerTree(); recordToast(message, GREEN, "✓"); System.out.println("  " + GREEN + BOLD + "✓ " + message + RESET); }

    /**
     * Prints an informational notice and queues a brief flash toast for immediate page refreshes.
     *
     * @param message informational text
     */
    public static void info(String message) { ConsoleAnimations.stopCornerTree(); recordToast(message, CYAN, "ℹ"); System.out.println("  " + CYAN + "ℹ " + message + RESET); }

    /** Clears any queued toast notification. */
    public static void clearToast() { pendingToastMessage = null; pendingToastTimestamp = 0L; }

    /**
     * Formats a star rating badge such as {@code ★★★★☆ 4.0(1)} or {@code ☆☆☆☆☆ New}.
     *
     * @param avg average rating
     * @param count rating count
     * @return formatted rating string
     */
    public static String stars(BigDecimal avg, int count) {
        if (count <= 0 || avg == null) {
            return MUTED + "☆☆☆☆☆ New    " + RESET;
        }
        int filled = Math.max(0, Math.min(5, avg.setScale(0, RoundingMode.HALF_UP).intValue()));
        return YELLOW + "★".repeat(filled) + MUTED + "☆".repeat(5 - filled) + RESET
                + " " + fit(String.format("%.1f(%d)", avg, count), 7);
    }

    /**
     * Renders a horizontal progress bar for thresholds such as free shipping.
     *
     * @param current current value
     * @param target target threshold
     * @param width character width of the bar
     * @return formatted progress bar string
     */
    public static String progressBar(BigDecimal current, BigDecimal target, int width) {
        double ratio = target.signum() <= 0 ? 1.0
                : Math.min(1.0, Math.max(0.0, current.doubleValue() / target.doubleValue()));
        int filled = (int) Math.round(ratio * width);
        return (ratio >= 1.0 ? GREEN : BRAND) + "█".repeat(filled)
                + MUTED + "░".repeat(Math.max(0, width - filled)) + RESET;
    }

    /**
     * Formats a colored role badge.
     *
     * @param role role name
     * @return styled role badge
     */
    public static String roleBadge(String role) {
        if ("ADMIN".equalsIgnoreCase(role)) return RED + BOLD + "[ADMIN]" + RESET;
        if ("SELLER".equalsIgnoreCase(role)) return MAGENTA + BOLD + "[SELLER]" + RESET;
        return CYAN + BOLD + "[CUSTOMER]" + RESET;
    }

    /** Clears the terminal screen and scrollback buffer, placing the cursor at row 1, column 1. */
    public static void clearScreen() {
        ConsoleAnimations.stopCornerTree();
        CenteredTerminalOutput.refreshLeftMargin();
        CenteredTerminalOutput.resetRecordedPage();
        System.out.print("\u001B[H\u001B[2J\u001B[3J");
        System.out.flush();
    }

    /**
     * Installs an ANSI-aware centering output stream on {@code System.out} so the fixed-width
     * storefront UI stays horizontally centered inside wider terminal windows and automatically
     * re-centers when the terminal is resized.
     */
    public static void installCenteredOutput() {
        CenteredTerminalOutput.install(
                ConsoleAnimations::pauseCornerTreeForResize,
                ConsoleAnimations::resumeCornerTreeAfterResize
        );
    }

    /**
     * Marks whether a multi-frame console animation is currently running so the background
     * page-replay watcher does not interrupt frame rendering.
     *
     * @param active true while a console animation is active
     */
    public static void setAnimationActive(boolean active) {
        CenteredTerminalOutput.setAnimationActive(active);
    }

    /**
     * Recomputes the horizontal left margin from the current terminal width.
     *
     * @return horizontal left margin in spaces (0 when terminal width is at most {@link #PAGE_WIDTH})
     */
    public static int refreshLeftMargin() {
        return CenteredTerminalOutput.refreshLeftMargin();
    }

    /**
     * Returns the currently active horizontal left margin in terminal columns.
     *
     * @return left margin in spaces
     */
    public static int getLeftMargin() {
        return CenteredTerminalOutput.getLeftMargin();
    }

    /**
     * Notifies the centering stream that the cursor is back at column 1 of a new line
     * (for example, right after user input terminated by Enter).
     */
    public static void markLineStart() {
        CenteredTerminalOutput.markLineStart();
    }

    /**
     * Suspends or resumes automatic horizontal margin injection for full-screen scenes
     * that manage their own absolute terminal coordinates.
     *
     * @param suspended true to bypass horizontal centering, false to resume it
     */
    public static void setCenteringSuspended(boolean suspended) {
        CenteredTerminalOutput.setSuspended(suspended);
    }

    /**
     * Writes raw ANSI output directly to the terminal without injecting margins or changing line state.
     *
     * @param text raw string to write
     */
    public static void writeRaw(String text) {
        CenteredTerminalOutput.writeRaw(text);
    }

    private static String formatActionButton(int number, String label, int colWidth) {
        String prefix = BRAND + BOLD + fit("[" + number + "]", 4) + RESET + " " + CYAN + "▸" + RESET + " ";
        return prefix + fit(label, Math.max(4, colWidth - 7));
    }

    private static String formatBreadcrumb(String breadcrumb) {
        if (breadcrumb == null || breadcrumb.isBlank()) return BOLD + "Home" + RESET;
        String[] parts = breadcrumb.split("\\s*>\\s*");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) sb.append(MUTED).append("  ›  ").append(RESET);
            sb.append(i == parts.length - 1 ? BOLD : MUTED).append(parts[i].trim()).append(RESET);
        }
        return sb.toString();
    }

    private static void recordToast(String message, String color, String icon) {
        pendingToastMessage = message;
        pendingToastColor = color;
        pendingToastIcon = icon;
        pendingToastTimestamp = System.currentTimeMillis();
    }

    private static void renderPendingToastIfFresh() {
        if (pendingToastMessage == null) return;
        long age = System.currentTimeMillis() - pendingToastTimestamp;
        String msg = pendingToastMessage, col = pendingToastColor, ico = pendingToastIcon;
        clearToast();
        if (age <= TOAST_TTL_MILLIS) {
            int inner = PAGE_WIDTH - 2;
            System.out.println(col + "┌" + "─".repeat(inner) + "┐" + RESET);
            System.out.println(col + "│" + RESET + fit("  " + col + BOLD + ico + "  " + msg + RESET, inner) + col + "│" + RESET);
            System.out.println(col + "└" + "─".repeat(inner) + "┘" + RESET);
        }
    }

    private static int[] fetchLiveBadges(int userId) {
        int cartQty = 0, spins = 0;
        String sql = "SELECT "
                + "(SELECT COALESCE(SUM(ci.quantity), 0) FROM cart_items ci "
                + " JOIN products p ON p.product_id = ci.product_id "
                + " JOIN users u ON u.user_id = p.seller_id "
                + " WHERE ci.user_id = ? AND p.is_active = 1 AND u.role = 'SELLER') AS cart_qty, "
                + "(SELECT COUNT(*) FROM orders o WHERE o.user_id = ? AND o.wheel_spun = 0) AS spins";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    cartQty = rs.getInt("cart_qty");
                    spins = rs.getInt("spins");
                }
            }
        } catch (Exception ignored) {
        }
        return new int[]{cartQty, spins};
    }
}
