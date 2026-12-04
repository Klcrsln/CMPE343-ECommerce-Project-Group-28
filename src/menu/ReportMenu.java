package menu;

import dao.AdminActionDAO;
import dao.ReportDAO;
import model.AdminAction;
import model.User;
import service.ProductService;
import util.ConsoleUI;
import util.InputHandler;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/**
 * Purchase history, sales history, statistics and admin-only listings and undo.
 */
final class ReportMenu {

    private static final ReportDAO reportDAO = new ReportDAO();
    private static final AdminActionDAO adminActionDAO = new AdminActionDAO();
    private static final ProductService productService = new ProductService();

    private ReportMenu() {
    }

    /**
     * Shows the signed-in user's own purchase history grouped by order.
     *
     * @param user signed-in user
     */
    static void purchaseHistory(User user) {
        try {
            ConsoleUI.title("MY PURCHASE HISTORY");
            List<String[]> rows = reportDAO.purchaseHistory(user.getUserId());
            if (rows.isEmpty()) {
                System.out.println("  You have not purchased anything yet.");
                return;
            }
            String divider = "─".repeat(74);
            String lastOrder = "";
            for (String[] r : rows) {
                if (!r[0].equals(lastOrder)) {
                    if (!lastOrder.isEmpty()) {
                        System.out.println(ConsoleUI.CYAN + divider + ConsoleUI.RESET);
                    }
                    System.out.println();
                    System.out.println(ConsoleUI.CYAN + divider + ConsoleUI.RESET);
                    System.out.println(ConsoleUI.YELLOW + ConsoleUI.BOLD + "  Order #" + r[0] + ConsoleUI.RESET
                            + "  │  Date: " + r[1]
                            + "  │  Total: " + ConsoleUI.GREEN + ConsoleUI.BOLD + r[6] + " TL" + ConsoleUI.RESET);
                    System.out.println(ConsoleUI.CYAN + divider + ConsoleUI.RESET);
                    lastOrder = r[0];
                }
                System.out.println("    • " + ConsoleUI.fit(r[2], 32)
                        + " x" + ConsoleUI.fit(r[3], 4)
                        + " @ " + ConsoleUI.fit(r[4] + " TL", 12)
                        + " = " + ConsoleUI.GREEN + r[5] + " TL" + ConsoleUI.RESET);
            }
            System.out.println(ConsoleUI.CYAN + divider + ConsoleUI.RESET);
        } catch (SQLException e) {
            ConsoleUI.error("Database error: " + e.getMessage());
        }
    }

    /**
     * Shows sales of the seller's own products.
     *
     * @param seller signed-in seller
     */
    static void sellerSales(User seller) {
        try {
            ConsoleUI.title("SALES OF MY PRODUCTS");
            List<String[]> rows = reportDAO.sellerSales(seller.getUserId());
            if (rows.isEmpty()) {
                System.out.println("  None of your products have been sold yet.");
                return;
            }
            String divider = "─".repeat(98);
            System.out.println(ConsoleUI.CYAN + divider + ConsoleUI.RESET);
            System.out.println(ConsoleUI.CYAN + ConsoleUI.BOLD
                    + ConsoleUI.fit("Order", 7) + " │ "
                    + ConsoleUI.fit("Date", 19) + " │ "
                    + ConsoleUI.fit("Buyer", 14) + " │ "
                    + ConsoleUI.fit("Product", 28) + " │ "
                    + ConsoleUI.fit("Qty", 4) + " │ "
                    + "Line Total" + ConsoleUI.RESET);
            System.out.println(ConsoleUI.CYAN + divider + ConsoleUI.RESET);
            for (String[] r : rows) {
                System.out.println(ConsoleUI.YELLOW + ConsoleUI.fit("#" + r[0], 7) + ConsoleUI.RESET + " │ "
                        + ConsoleUI.fit(r[1], 19) + " │ "
                        + ConsoleUI.fit(r[2], 14) + " │ "
                        + ConsoleUI.fit(r[3], 28) + " │ "
                        + ConsoleUI.fit(r[4], 4) + " │ "
                        + ConsoleUI.GREEN + r[5] + " TL" + ConsoleUI.RESET);
            }
            System.out.println(ConsoleUI.CYAN + divider + ConsoleUI.RESET);
        } catch (SQLException e) {
            ConsoleUI.error("Database error: " + e.getMessage());
        }
    }

    /**
     * Shows statistics: the seller's own, or system-wide ones for admins.
     *
     * @param user signed-in seller or admin
     */
    static void statistics(User user) {
        try {
            boolean admin = user.getRole() == model.Role.ADMIN;
            ConsoleUI.title(admin ? "SYSTEM STATISTICS" : "MY STATISTICS");
            Map<String, String> stats = admin ? reportDAO.systemStatistics()
                    : reportDAO.sellerStatistics(user.getUserId());
            String divider = "─".repeat(58);
            System.out.println(ConsoleUI.CYAN + divider + ConsoleUI.RESET);
            System.out.println(ConsoleUI.CYAN + ConsoleUI.BOLD
                    + ConsoleUI.fit("Metric", 32) + " │ " + "Value" + ConsoleUI.RESET);
            System.out.println(ConsoleUI.CYAN + divider + ConsoleUI.RESET);
            for (Map.Entry<String, String> e : stats.entrySet()) {
                System.out.println(ConsoleUI.fit(e.getKey(), 32) + " │ "
                        + ConsoleUI.GREEN + ConsoleUI.BOLD + e.getValue() + ConsoleUI.RESET);
            }
            System.out.println(ConsoleUI.CYAN + divider + ConsoleUI.RESET);
        } catch (SQLException e) {
            ConsoleUI.error("Database error: " + e.getMessage());
        }
    }

    /** Lists all users (admin view, read-only). */
    static void listUsers() {
        try {
            ConsoleUI.title("ALL USERS");
            String divider = "─".repeat(124);
            System.out.println(ConsoleUI.CYAN + divider + ConsoleUI.RESET);
            System.out.println(ConsoleUI.CYAN + ConsoleUI.BOLD
                    + ConsoleUI.fit("ID", 4) + " │ "
                    + ConsoleUI.fit("Username", 15) + " │ "
                    + ConsoleUI.fit("Full Name", 24) + " │ "
                    + ConsoleUI.fit("Email", 28) + " │ "
                    + ConsoleUI.fit("Role", 9) + " │ "
                    + ConsoleUI.fit("Seller Status", 13) + " │ "
                    + "Created" + ConsoleUI.RESET);
            System.out.println(ConsoleUI.CYAN + divider + ConsoleUI.RESET);
            List<String[]> users = reportDAO.listUsers();
            for (String[] r : users) {
                System.out.println(ConsoleUI.YELLOW + ConsoleUI.fit(r[0], 4) + ConsoleUI.RESET + " │ "
                        + ConsoleUI.fit(r[1], 15) + " │ "
                        + ConsoleUI.fit(r[2], 24) + " │ "
                        + ConsoleUI.fit(r[3], 28) + " │ "
                        + ConsoleUI.MAGENTA + ConsoleUI.fit(r[4], 9) + ConsoleUI.RESET + " │ "
                        + ConsoleUI.fit(r[5], 13) + " │ "
                        + r[6]);
            }
            System.out.println(ConsoleUI.CYAN + divider + ConsoleUI.RESET);
            System.out.println("  Total: " + users.size() + " user(s).");
        } catch (SQLException e) {
            ConsoleUI.error("Database error: " + e.getMessage());
        }
    }

    /** Lists all products including deleted ones (admin view, read-only). */
    static void listAllProducts() {
        try {
            ConsoleUI.title("ALL PRODUCTS");
            ProductMenu.printTable(productService.listAll());
        } catch (SQLException e) {
            ConsoleUI.error("Database error: " + e.getMessage());
        }
    }

    /**
     * Lets an admin undo his or her most recent administrative action after confirmation.
     *
     * @param admin signed-in admin
     */
    static void undoAdminAction(User admin) {
        try {
            ConsoleUI.title("UNDO ADMIN ACTION");
            AdminAction last = adminActionDAO.findLastUndoable(admin.getUserId());
            if (last == null) {
                System.out.println("  You have no administrative actions to undo.");
                return;
            }
            String divider = "─".repeat(58);
            System.out.println(ConsoleUI.CYAN + divider + ConsoleUI.RESET);
            System.out.println("  Action      : " + ConsoleUI.YELLOW + last.getActionType() + ConsoleUI.RESET);
            System.out.println("  Target User : " + ConsoleUI.BOLD + last.getTargetUsername() + ConsoleUI.RESET);
            System.out.println("  Change      : " + last.getOldRole() + "/" + last.getOldStatus()
                    + "  →  " + last.getNewRole() + "/" + last.getNewStatus());
            System.out.println(ConsoleUI.CYAN + divider + ConsoleUI.RESET);
            if (!InputHandler.readYesNo("Undo this action? (yes/no): ")) {
                System.out.println("  Nothing was changed.");
                return;
            }
            if (adminActionDAO.undo(admin.getUserId(), last)) {
                ConsoleUI.success("Action undone. The application is pending again.");
            } else {
                ConsoleUI.error("The user has changed since this action, so it cannot be undone.");
            }
        } catch (SQLException e) {
            ConsoleUI.error("Database error: " + e.getMessage());
        }
    }
}
