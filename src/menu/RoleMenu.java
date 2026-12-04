package menu;

import model.SellerStatus;
import model.User;
import service.SellerApplicationService;
import util.InputHandler;

import java.sql.SQLException;
import java.util.List;

/**
 * Routes authenticated users to a menu for their assigned role.
 */
public final class RoleMenu {

    private static final SellerApplicationService sellerApplicationService = new SellerApplicationService();

    private RoleMenu() {
    }

    /**
     * Displays the menu for the authenticated user's role until logout is selected.
     *
     * @param user authenticated account
     */
    public static void show(User user) {
        if (user == null) {
            throw new IllegalArgumentException("A logged-in user is required.");
        }

        AccountSettingsMenu accountSettingsMenu = new AccountSettingsMenu();
        while (true) {
            List<String> options = user.getMenuOptions();
            System.out.println("\n========== " + user.getMenuTitle() + " ==========");
            System.out.printf("Signed in as: %s (%s)%n", user.getFullName(), user.getRole());
            for (int index = 0; index < options.size(); index++) {
                System.out.printf("%d. %s%n", index + 1, options.get(index));
            }
            System.out.println("0. Log out");

            int choice = InputHandler.readInt("Choose an option: ");
            if (choice == 0) {
                System.out.println("You have been logged out.");
                return;
            }
            if (choice < 0 || choice > options.size()) {
                System.out.println("Invalid choice. Select an option shown above.");
                continue;
            }

            switch (options.get(choice - 1)) {
                case "Shopping Cart / Checkout":
                    CartMenu.show(user.getUserId());
                    break;
                case "Seller Application":
                    showSellerApplication(user);
                    break;
                case "Review Seller Applications":
                    SellerReviewMenu.show(user, sellerApplicationService);
                    break;
                case "Undo My Last Admin Action":
                    ReportMenu.undoAdminAction(user);
                    break;
                case "View All Users":
                    ReportMenu.listUsers();
                    break;
                case "Account Settings":
                    user = accountSettingsMenu.show(user);
                    break;
                default:
                    System.out.println("Invalid choice. Select an option shown above.");
            }
        }
    }

    /**
     * Displays the customer's current seller application status and offers to apply when eligible.
     */
    private static void showSellerApplication(User user) {
        try {
            User customer = sellerApplicationService.loadCustomer(user);
            SellerStatus status = customer.getSellerStatus();
            System.out.println("Seller application status: " + status);
            if (status == SellerStatus.PENDING) {
                System.out.println("Your application is awaiting admin review.");
                return;
            }

            if (InputHandler.readYesNo("Apply to become a seller? (yes/no): ")) {
                if (sellerApplicationService.submit(customer)) {
                    System.out.println("Application submitted. Your status is now PENDING.");
                } else {
                    System.out.println("Your account or application status has changed. Reopen this menu to check it.");
                }
            }
        } catch (IllegalStateException e) {
            System.out.println(e.getMessage());
        } catch (SQLException e) {
            System.out.println("Could not process the seller application because of a database error.");
        }
    }
}
