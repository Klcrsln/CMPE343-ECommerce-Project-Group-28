package menu;

import model.SellerApplication;
import model.User;
import service.SellerApplicationService;
import util.InputHandler;

import java.sql.SQLException;
import java.util.List;

/**
 * Allows an administrator to review pending seller applications.
 */
final class SellerReviewMenu {

    private SellerReviewMenu() {
    }

    /**
     * Displays pending applications until the administrator returns to the role menu.
     *
     * @param admin signed-in administrator
     * @param service seller application service
     */
    static void show(User admin, SellerApplicationService service) {
        try {
            while (true) {
                List<SellerApplication> applications = service.listPending(admin);
                System.out.println("\n=== PENDING SELLER APPLICATIONS ===");
                if (applications.isEmpty()) {
                    System.out.println("There are no pending seller applications.");
                    return;
                }

                for (SellerApplication application : applications) {
                    System.out.printf("%d. %s (%s)%n", application.getUserId(),
                            application.getFullName(), application.getUsername());
                }
                int userId = InputHandler.readInt("Applicant ID (0 to return): ");
                if (userId == 0) {
                    return;
                }

                SellerApplication selected = applications.stream()
                        .filter(application -> application.getUserId() == userId)
                        .findFirst().orElse(null);
                if (selected == null) {
                    System.out.println("Choose an applicant ID from the list.");
                    continue;
                }
                review(admin, service, selected);
            }
        } catch (SQLException e) {
            System.out.println("Could not review seller applications because of a database error.");
        }
    }

    /**
     * Prompts for a decision on the selected application and shows the saved result.
     */
    private static void review(User admin, SellerApplicationService service, SellerApplication application)
            throws SQLException {
        System.out.printf("Application for %s (%s)%n", application.getFullName(), application.getUsername());
        int choice = InputHandler.readInt("1. Approve | 2. Reject | 0. Back: ");
        switch (choice) {
            case 1:
            case 2:
                boolean approved = choice == 1;
                if (service.review(admin, application, approved)) {
                    System.out.println(approved ? "Application approved." : "Application rejected.");
                } else {
                    System.out.println("The application or your account has changed. No decision was saved.");
                }
                break;
            case 0:
                break;
            default:
                System.out.println("Invalid choice. Please select 0, 1, or 2.");
        }
    }
}
