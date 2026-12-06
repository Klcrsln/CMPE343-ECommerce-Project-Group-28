package menu;

import model.SellerApplication;
import model.User;
import service.SellerApplicationService;
import util.ConsoleUI;
import util.InputHandler;

import java.sql.SQLException;
import java.util.List;

/**
 * Administrator screen for reviewing and approving or rejecting pending seller applications.
 */
final class SellerReviewMenu {

    private SellerReviewMenu() {
    }

    /**
     * Displays pending applications until the administrator returns to the admin dashboard.
     *
     * @param admin signed-in administrator
     * @param service seller application service
     */
    static void show(User admin, SellerApplicationService service) {
        try {
            while (true) {
                ConsoleUI.page("Seller Applications", "Home > Admin Panel > Review Seller Applications");
                List<SellerApplication> applications = service.listPending(admin);

                if (applications.isEmpty()) {
                    ConsoleUI.emptyState(
                            "No pending seller applications.",
                            "All customer applications have been reviewed."
                    );
                    InputHandler.waitForEnter();
                    return;
                }

                renderApplicationsTable(applications);
                System.out.println();

                int userId = InputHandler.readInt("Enter Applicant User ID to review (0 to return): ");
                if (userId == 0) {
                    return;
                }

                SellerApplication selected = applications.stream()
                        .filter(application -> application.getUserId() == userId)
                        .findFirst().orElse(null);
                if (selected == null) {
                    ConsoleUI.error("Please select a User ID shown in the pending table above.");
                    continue;
                }
                review(admin, service, selected);
            }
        } catch (SQLException e) {
            ConsoleUI.error("Could not review seller applications due to a database error.");
            InputHandler.waitForEnter();
        }
    }

    private static void renderApplicationsTable(List<SellerApplication> applications) {
        int inner = ConsoleUI.PAGE_WIDTH - 2;
        System.out.println(ConsoleUI.MUTED + "┌" + "─".repeat(inner) + "┐" + ConsoleUI.RESET);
        String header = "  "
                + ConsoleUI.fit("User ID", 10) + " │ "
                + ConsoleUI.fit("Username", 22) + " │ "
                + ConsoleUI.fit("Full Name", 36) + " │ "
                + "Status";
        System.out.println(ConsoleUI.MUTED + "│" + ConsoleUI.RESET
                + ConsoleUI.CYAN + ConsoleUI.BOLD + ConsoleUI.fit(header, inner) + ConsoleUI.RESET
                + ConsoleUI.MUTED + "│" + ConsoleUI.RESET);
        System.out.println(ConsoleUI.MUTED + "├" + "─".repeat(inner) + "┤" + ConsoleUI.RESET);

        for (SellerApplication app : applications) {
            String row = "  "
                    + ConsoleUI.BRAND + ConsoleUI.BOLD + ConsoleUI.fit("#" + app.getUserId(), 10) + ConsoleUI.RESET
                    + ConsoleUI.MUTED + " │ " + ConsoleUI.RESET + ConsoleUI.fit("@" + app.getUsername(), 22)
                    + ConsoleUI.MUTED + " │ " + ConsoleUI.RESET + ConsoleUI.BOLD + ConsoleUI.fit(app.getFullName(), 36) + ConsoleUI.RESET
                    + ConsoleUI.MUTED + " │ " + ConsoleUI.RESET + ConsoleUI.YELLOW + ConsoleUI.BOLD + "[PENDING REVIEW]" + ConsoleUI.RESET;
            System.out.println(ConsoleUI.MUTED + "│" + ConsoleUI.RESET
                    + ConsoleUI.fit(row, inner)
                    + ConsoleUI.MUTED + "│" + ConsoleUI.RESET);
        }
        System.out.println(ConsoleUI.MUTED + "└" + "─".repeat(inner) + "┘" + ConsoleUI.RESET);
    }

    private static void review(User admin, SellerApplicationService service, SellerApplication application)
            throws SQLException {
        ConsoleUI.page("Review Application", "Home > Admin Panel > Seller Applications > Review");
        ConsoleUI.section("Reviewing Applicant: " + application.getFullName() + " (@" + application.getUsername() + ")");
        ConsoleUI.menuOption(1, "Approve — Upgrade account to SELLER");
        ConsoleUI.menuOption(2, "Reject  — Decline seller application");
        ConsoleUI.menuOption(0, "Cancel");

        int choice = InputHandler.readInt("Decision: ");
        switch (choice) {
            case 1:
            case 2:
                boolean approved = (choice == 1);
                if (service.review(admin, application, approved)) {
                    if (approved) {
                        ConsoleUI.success("Approved @" + application.getUsername() + " as a verified SELLER.");
                    } else {
                        ConsoleUI.info("Rejected seller application for @" + application.getUsername() + ".");
                    }
                } else {
                    ConsoleUI.error("The application or your account changed concurrently. No decision was saved.");
                }
                break;
            case 0:
                break;
            default:
                ConsoleUI.error("Invalid choice. Please select 1, 2, or 0.");
        }
    }

    /**
     * Displays approved sellers and allows an administrator to demote a seller back to a regular customer.
     *
     * @param admin signed-in administrator
     * @param service seller application service
     */
    static void showRevoke(User admin, SellerApplicationService service) {
        try {
            while (true) {
                ConsoleUI.page("Manage Sellers", "Home > Admin Panel > Revoke Seller Role");
                List<SellerApplication> sellers = service.listApprovedSellers(admin);

                if (sellers.isEmpty()) {
                    ConsoleUI.emptyState(
                            "No active sellers found.",
                            "There are currently no approved seller accounts to demote."
                    );
                    InputHandler.waitForEnter();
                    return;
                }

                renderSellersTable(sellers);
                System.out.println();

                int userId = InputHandler.readInt("Enter Seller User ID to demote to Customer (0 to return): ");
                if (userId == 0) {
                    return;
                }

                SellerApplication selected = sellers.stream()
                        .filter(s -> s.getUserId() == userId)
                        .findFirst().orElse(null);
                if (selected == null) {
                    ConsoleUI.error("Please select a Seller User ID shown in the table above.");
                    continue;
                }

                ConsoleUI.section("Demote Seller: " + selected.getFullName() + " (@" + selected.getUsername() + ")");
                if (InputHandler.readYesNo("Demote @" + selected.getUsername() + " from SELLER to CUSTOMER? (y/n): ")) {
                    if (service.revokeSeller(admin, selected)) {
                        ConsoleUI.success("Demoted @" + selected.getUsername() + " back to a regular CUSTOMER.");
                    } else {
                        ConsoleUI.error("The seller account changed concurrently. No change was saved.");
                    }
                } else {
                    ConsoleUI.info("Operation cancelled.");
                }
            }
        } catch (SQLException e) {
            ConsoleUI.error("Could not update seller role due to a database error.");
            InputHandler.waitForEnter();
        }
    }

    private static void renderSellersTable(List<SellerApplication> sellers) {
        int inner = ConsoleUI.PAGE_WIDTH - 2;
        System.out.println(ConsoleUI.MUTED + "┌" + "─".repeat(inner) + "┐" + ConsoleUI.RESET);
        String header = "  "
                + ConsoleUI.fit("User ID", 10) + " │ "
                + ConsoleUI.fit("Username", 22) + " │ "
                + ConsoleUI.fit("Full Name", 36) + " │ "
                + "Current Role";
        System.out.println(ConsoleUI.MUTED + "│" + ConsoleUI.RESET
                + ConsoleUI.CYAN + ConsoleUI.BOLD + ConsoleUI.fit(header, inner) + ConsoleUI.RESET
                + ConsoleUI.MUTED + "│" + ConsoleUI.RESET);
        System.out.println(ConsoleUI.MUTED + "├" + "─".repeat(inner) + "┤" + ConsoleUI.RESET);

        for (SellerApplication s : sellers) {
            String row = "  "
                    + ConsoleUI.BRAND + ConsoleUI.BOLD + ConsoleUI.fit("#" + s.getUserId(), 10) + ConsoleUI.RESET
                    + ConsoleUI.MUTED + " │ " + ConsoleUI.RESET + ConsoleUI.fit("@" + s.getUsername(), 22)
                    + ConsoleUI.MUTED + " │ " + ConsoleUI.RESET + ConsoleUI.BOLD + ConsoleUI.fit(s.getFullName(), 36) + ConsoleUI.RESET
                    + ConsoleUI.MUTED + " │ " + ConsoleUI.RESET + ConsoleUI.MAGENTA + ConsoleUI.BOLD + "[SELLER]" + ConsoleUI.RESET;
            System.out.println(ConsoleUI.MUTED + "│" + ConsoleUI.RESET
                    + ConsoleUI.fit(row, inner)
                    + ConsoleUI.MUTED + "│" + ConsoleUI.RESET);
        }
        System.out.println(ConsoleUI.MUTED + "└" + "─".repeat(inner) + "┘" + ConsoleUI.RESET);
    }
}
