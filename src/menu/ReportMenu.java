package menu;

import dao.AdminActionDAO;
import dao.ReportDAO;
import model.AdminAction;
import model.Role;
import model.User;
import service.ProductService;
import util.ConsoleUI;
import util.InputHandler;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/**
 * Website-styled reporting pages: purchase history cards, seller sales ledger, KPI metrics and admin directories.
 */
final class ReportMenu {

    private static final ReportDAO reportDAO = new ReportDAO();
    private static final AdminActionDAO adminActionDAO = new AdminActionDAO();
    private static final ProductService productService = new ProductService();

    private ReportMenu() {
    }

    /**
     * Shows the signed-in user's own purchase history grouped into order cards.
     *
     * @param user signed-in user
     */
    static void purchaseHistory(User user) {
        try {
            ConsoleUI.page("My Purchase History", "Home > Storefront > Purchase History");
            List<String[]> rows = reportDAO.purchaseHistory(user.getUserId());
            if (rows.isEmpty()) {
                ConsoleUI.emptyState(
                        "You have not placed any orders yet.",
                        "Your completed Cash-on-Delivery orders and item snapshots will appear here."
                );
                InputHandler.waitForEnter();
                return;
            }

            int inner = ConsoleUI.PAGE_WIDTH - 2;
            String lastOrder = "";
            for (String[] r : rows) {
                if (!r[0].equals(lastOrder)) {
                    if (!lastOrder.isEmpty()) {
                        System.out.println(ConsoleUI.MUTED + "└" + "─".repeat(inner) + "┘" + ConsoleUI.RESET);
                    }
                    System.out.println();
                    System.out.println(ConsoleUI.MUTED + "┌" + "─".repeat(inner) + "┐" + ConsoleUI.RESET);
                    String headLeft = "  " + ConsoleUI.BRAND + ConsoleUI.BOLD + "ORDER #" + r[0] + ConsoleUI.RESET
                            + ConsoleUI.MUTED + "   │   Placed on: " + ConsoleUI.RESET + r[1]
                            + ConsoleUI.MUTED + "   │   " + ConsoleUI.RESET + ConsoleUI.GREEN + "[DELIVERED]" + ConsoleUI.RESET;
                    String headRight = "Grand Total: " + ConsoleUI.GREEN + ConsoleUI.BOLD + r[6] + " TL  " + ConsoleUI.RESET;
                    System.out.println(ConsoleUI.MUTED + "│" + ConsoleUI.RESET
                            + ConsoleUI.splitRow(headLeft, headRight, inner)
                            + ConsoleUI.MUTED + "│" + ConsoleUI.RESET);
                    System.out.println(ConsoleUI.MUTED + "├" + "─".repeat(inner) + "┤" + ConsoleUI.RESET);
                    lastOrder = r[0];
                }
                String idTag = ConsoleUI.BRAND + ConsoleUI.BOLD + ConsoleUI.fit("#" + r[7], 5) + ConsoleUI.RESET + " ";
                String itemLeft = "    • " + idTag + ConsoleUI.BOLD + ConsoleUI.fit(r[2], 38) + ConsoleUI.RESET
                        + ConsoleUI.MUTED + "  Qty: " + ConsoleUI.RESET + ConsoleUI.fit("x" + r[3], 6)
                        + ConsoleUI.MUTED + "  Unit: " + ConsoleUI.RESET + ConsoleUI.fit(r[4] + " TL", 14);
                String itemRight = ConsoleUI.GREEN + r[5] + " TL  " + ConsoleUI.RESET;
                System.out.println(ConsoleUI.MUTED + "│" + ConsoleUI.RESET
                        + ConsoleUI.splitRow(itemLeft, itemRight, inner)
                        + ConsoleUI.MUTED + "│" + ConsoleUI.RESET);
            }
            System.out.println(ConsoleUI.MUTED + "└" + "─".repeat(inner) + "┘" + ConsoleUI.RESET);
            InputHandler.waitForEnter();
        } catch (SQLException e) {
            ConsoleUI.error("Database error: " + e.getMessage());
            InputHandler.waitForEnter();
        }
    }

    /**
     * Shows sales of the seller's own products.
     *
     * @param seller signed-in seller
     */
    static void sellerSales(User seller) {
        try {
            ConsoleUI.page("Sales Ledger", "Home > Seller Center > Sales of My Products");
            List<String[]> rows = reportDAO.sellerSales(seller.getUserId());
            if (rows.isEmpty()) {
                ConsoleUI.emptyState(
                        "None of your products have been sold yet.",
                        "Completed customer orders containing your products will appear here automatically."
                );
                InputHandler.waitForEnter();
                return;
            }

            int inner = ConsoleUI.PAGE_WIDTH - 2;
            System.out.println(ConsoleUI.MUTED + "┌" + "─".repeat(inner) + "┐" + ConsoleUI.RESET);
            String header = "  "
                    + ConsoleUI.fit("Order", 9) + " │ "
                    + ConsoleUI.fit("Date", 21) + " │ "
                    + ConsoleUI.fit("Buyer", 18) + " │ "
                    + ConsoleUI.fit("Product", 37) + " │ "
                    + ConsoleUI.fit("Qty", 6) + " │ "
                    + ConsoleUI.fitRight("Line Total", 14);
            System.out.println(ConsoleUI.MUTED + "│" + ConsoleUI.RESET
                    + ConsoleUI.CYAN + ConsoleUI.BOLD + ConsoleUI.fit(header, inner) + ConsoleUI.RESET
                    + ConsoleUI.MUTED + "│" + ConsoleUI.RESET);
            System.out.println(ConsoleUI.MUTED + "├" + "─".repeat(inner) + "┤" + ConsoleUI.RESET);

            for (String[] r : rows) {
                String row = "  "
                        + ConsoleUI.BRAND + ConsoleUI.BOLD + ConsoleUI.fit("#" + r[0], 9) + ConsoleUI.RESET
                        + ConsoleUI.MUTED + " │ " + ConsoleUI.RESET + ConsoleUI.fit(r[1], 21)
                        + ConsoleUI.MUTED + " │ " + ConsoleUI.RESET + ConsoleUI.fit("@" + r[2], 18)
                        + ConsoleUI.MUTED + " │ " + ConsoleUI.RESET + ConsoleUI.BOLD + ConsoleUI.fit(r[3], 37) + ConsoleUI.RESET
                        + ConsoleUI.MUTED + " │ " + ConsoleUI.RESET + ConsoleUI.fit("x" + r[4], 6)
                        + ConsoleUI.MUTED + " │ " + ConsoleUI.RESET + ConsoleUI.GREEN + ConsoleUI.BOLD
                        + ConsoleUI.fitRight(r[5] + " TL", 14) + ConsoleUI.RESET;
                System.out.println(ConsoleUI.MUTED + "│" + ConsoleUI.RESET
                        + ConsoleUI.fit(row, inner)
                        + ConsoleUI.MUTED + "│" + ConsoleUI.RESET);
            }
            System.out.println(ConsoleUI.MUTED + "└" + "─".repeat(inner) + "┘" + ConsoleUI.RESET);
            InputHandler.waitForEnter();
        } catch (SQLException e) {
            ConsoleUI.error("Database error: " + e.getMessage());
            InputHandler.waitForEnter();
        }
    }

    /**
     * Shows KPI statistics cards: the seller's own, or system-wide ones for admins.
     *
     * @param user signed-in seller or admin
     */
    static void statistics(User user) {
        try {
            boolean admin = user.getRole() == Role.ADMIN;
            String title = admin ? "System Analytics" : "Seller Analytics";
            String crumb = admin ? "Home > Admin Panel > System Statistics" : "Home > Seller Center > My Statistics";
            ConsoleUI.page(title, crumb);

            Map<String, String> stats = admin
                    ? reportDAO.systemStatistics()
                    : reportDAO.sellerStatistics(user.getUserId());

            int inner = ConsoleUI.PAGE_WIDTH - 2;
            System.out.println(ConsoleUI.MUTED + "┌─ " + ConsoleUI.CYAN + ConsoleUI.BOLD
                    + (admin ? "PLATFORM KPI METRICS " : "SELLER PERFORMANCE METRICS ")
                    + ConsoleUI.RESET + ConsoleUI.MUTED + "─".repeat(admin ? inner - 23 : inner - 29) + "┐" + ConsoleUI.RESET);

            for (Map.Entry<String, String> e : stats.entrySet()) {
                String row = ConsoleUI.splitRow(
                        "  ◆  " + ConsoleUI.BOLD + e.getKey() + ConsoleUI.RESET,
                        ConsoleUI.GREEN + ConsoleUI.BOLD + e.getValue() + "    " + ConsoleUI.RESET,
                        inner);
                System.out.println(ConsoleUI.MUTED + "│" + ConsoleUI.RESET + row + ConsoleUI.MUTED + "│" + ConsoleUI.RESET);
            }
            System.out.println(ConsoleUI.MUTED + "└" + "─".repeat(inner) + "┘" + ConsoleUI.RESET);
            InputHandler.waitForEnter();
        } catch (SQLException e) {
            ConsoleUI.error("Database error: " + e.getMessage());
            InputHandler.waitForEnter();
        }
    }

    /** Lists all users in a formatted directory table (admin view, read-only). */
    static void listUsers() {
        try {
            ConsoleUI.page("User Directory", "Home > Admin Panel > All Users");
            List<String[]> users = reportDAO.listUsers();
            int inner = ConsoleUI.PAGE_WIDTH - 2;

            System.out.println(ConsoleUI.MUTED + "┌" + "─".repeat(inner) + "┐" + ConsoleUI.RESET);
            String header = " "
                    + ConsoleUI.fit("ID", 4) + " │ "
                    + ConsoleUI.fit("Username", 15) + " │ "
                    + ConsoleUI.fit("Full Name", 23) + " │ "
                    + ConsoleUI.fit("Email", 27) + " │ "
                    + ConsoleUI.fit("Role", 11) + " │ "
                    + ConsoleUI.fit("Seller Status", 13) + " │ "
                    + "Registered";
            System.out.println(ConsoleUI.MUTED + "│" + ConsoleUI.RESET
                    + ConsoleUI.CYAN + ConsoleUI.BOLD + ConsoleUI.fit(header, inner) + ConsoleUI.RESET
                    + ConsoleUI.MUTED + "│" + ConsoleUI.RESET);
            System.out.println(ConsoleUI.MUTED + "├" + "─".repeat(inner) + "┤" + ConsoleUI.RESET);

            for (String[] r : users) {
                String row = " "
                        + ConsoleUI.BRAND + ConsoleUI.BOLD + ConsoleUI.fit("#" + r[0], 4) + ConsoleUI.RESET
                        + ConsoleUI.MUTED + " │ " + ConsoleUI.RESET + ConsoleUI.fit("@" + r[1], 15)
                        + ConsoleUI.MUTED + " │ " + ConsoleUI.RESET + ConsoleUI.BOLD + ConsoleUI.fit(r[2], 23) + ConsoleUI.RESET
                        + ConsoleUI.MUTED + " │ " + ConsoleUI.RESET + ConsoleUI.fit(r[3], 27)
                        + ConsoleUI.MUTED + " │ " + ConsoleUI.RESET + ConsoleUI.fit(ConsoleUI.roleBadge(r[4]), 11)
                        + ConsoleUI.MUTED + " │ " + ConsoleUI.RESET + ConsoleUI.fit(r[5], 13)
                        + ConsoleUI.MUTED + " │ " + ConsoleUI.RESET + ConsoleUI.MUTED + ConsoleUI.fit(r[6], 10) + ConsoleUI.RESET;
                System.out.println(ConsoleUI.MUTED + "│" + ConsoleUI.RESET
                        + ConsoleUI.fit(row, inner)
                        + ConsoleUI.MUTED + "│" + ConsoleUI.RESET);
            }
            System.out.println(ConsoleUI.MUTED + "├" + "─".repeat(inner) + "┤" + ConsoleUI.RESET);
            System.out.println(ConsoleUI.MUTED + "│" + ConsoleUI.RESET
                    + ConsoleUI.fit("  Total Registered Accounts: " + users.size(), inner)
                    + ConsoleUI.MUTED + "│" + ConsoleUI.RESET);
            System.out.println(ConsoleUI.MUTED + "└" + "─".repeat(inner) + "┘" + ConsoleUI.RESET);
            InputHandler.waitForEnter();
        } catch (SQLException e) {
            ConsoleUI.error("Database error: " + e.getMessage());
            InputHandler.waitForEnter();
        }
    }

    /** Lists all products including deleted ones (admin view, read-only). */
    static void listAllProducts() {
        try {
            ConsoleUI.page("Master Product Audit", "Home > Admin Panel > All Products");
            ProductMenu.printTable(productService.listAll());
            InputHandler.waitForEnter();
        } catch (SQLException e) {
            ConsoleUI.error("Database error: " + e.getMessage());
            InputHandler.waitForEnter();
        }
    }

    /**
     * Lets an admin undo his or her most recent administrative action after confirmation.
     *
     * @param admin signed-in admin
     */
    static void undoAdminAction(User admin) {
        try {
            ConsoleUI.page("Undo Admin Action", "Home > Admin Panel > Undo Last Action");
            AdminAction last = adminActionDAO.findLastUndoable(admin.getUserId());
            if (last == null) {
                ConsoleUI.emptyState(
                        "No undoable administrative actions found.",
                        "Your most recent seller approval, rejection or role revocation can be reverted from this page."
                );
                InputHandler.waitForEnter();
                return;
            }

            int inner = ConsoleUI.PAGE_WIDTH - 2;
            System.out.println(ConsoleUI.MUTED + "┌─ " + ConsoleUI.YELLOW + ConsoleUI.BOLD
                    + "MOST RECENT ADMIN ACTION " + ConsoleUI.RESET
                    + ConsoleUI.MUTED + "─".repeat(inner - 27) + "┐" + ConsoleUI.RESET);
            System.out.println(ConsoleUI.MUTED + "│" + ConsoleUI.RESET
                    + ConsoleUI.fit("  Action Type : " + ConsoleUI.BRAND + ConsoleUI.BOLD + last.getActionType() + ConsoleUI.RESET, inner)
                    + ConsoleUI.MUTED + "│" + ConsoleUI.RESET);
            System.out.println(ConsoleUI.MUTED + "│" + ConsoleUI.RESET
                    + ConsoleUI.fit("  Target User : @" + ConsoleUI.BOLD + last.getTargetUsername() + ConsoleUI.RESET, inner)
                    + ConsoleUI.MUTED + "│" + ConsoleUI.RESET);
            System.out.println(ConsoleUI.MUTED + "│" + ConsoleUI.RESET
                    + ConsoleUI.fit("  Transition  : " + last.getOldRole() + " / " + last.getOldStatus()
                    + "   ──▶   " + last.getNewRole() + " / " + last.getNewStatus(), inner)
                    + ConsoleUI.MUTED + "│" + ConsoleUI.RESET);
            System.out.println(ConsoleUI.MUTED + "└" + "─".repeat(inner) + "┘" + ConsoleUI.RESET);
            System.out.println();

            if (!InputHandler.readYesNo("Revert this administrative action now? (y/n): ")) {
                ConsoleUI.info("Undo cancelled — no changes were made.");
                return;
            }
            if (adminActionDAO.undo(admin.getUserId(), last)) {
                ConsoleUI.success("Action reverted! @" + last.getTargetUsername()
                        + " restored to " + last.getOldRole() + " (" + last.getOldStatus() + ").");
            } else {
                ConsoleUI.error("Target account changed since this action, so it can no longer be undone.");
            }
        } catch (SQLException e) {
            ConsoleUI.error("Database error: " + e.getMessage());
            InputHandler.waitForEnter();
        }
    }
}
