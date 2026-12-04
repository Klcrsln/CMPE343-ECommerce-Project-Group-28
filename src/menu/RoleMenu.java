package menu;

import model.SellerStatus;
import model.User;
import service.SellerApplicationService;
import util.ConsoleUI;
import util.InputHandler;

import java.sql.SQLException;
import java.util.List;

/**
 * Displays the authenticated user's role menu using polymorphic User behavior.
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
        ConsoleUI.setCurrentUser(user);

        boolean loggedIn = true;
        while (loggedIn) {
            List<String> options = user.getMenuOptions();
            ConsoleUI.title(user.getMenuTitle());
            for (int i = 0; i < options.size(); i++) {
                ConsoleUI.menuOption(i + 1, options.get(i));
            }
            ConsoleUI.menuOption(0, "Log out");

            int choice = InputHandler.readInt("Choose an option: ");
            if (choice == 0) {
                loggedIn = false;
                System.out.println("You have been logged out.");
                continue;
            }
            if (choice < 0 || choice > options.size()) {
                ConsoleUI.error("Invalid choice. Select an option shown above.");
                continue;
            }

            switch (options.get(choice - 1)) {
                case "Browse / Search Products":
                    ProductMenu.show(user);
                    break;
                case "Shopping Cart / Checkout":
                    CartMenu.show(user.getUserId());
                    break;
                case "My Coupons & Wheel":
                    CouponMenu.show(user.getUserId());
                    break;
                case "My Purchase History":
                    ReportMenu.purchaseHistory(user);
                    break;
                case "Seller Application":
                    showSellerApplication(user);
                    break;
                case "My Products (add / update / delete)":
                    SellerProductMenu.show(user);
                    break;
                case "Sales of My Products":
                    ReportMenu.sellerSales(user);
                    break;
                case "My Statistics":
                case "System Statistics":
                    ReportMenu.statistics(user);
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
                case "View All Products":
                    ReportMenu.listAllProducts();
                    break;
                case "Account Settings":
                    user = accountSettingsMenu.show(user);
                    ConsoleUI.setCurrentUser(user);
                    break;
                default:
                    ConsoleUI.error("Invalid choice. Select an option shown above.");
            }
        }
        ConsoleUI.setCurrentUser(null);
    }

    /**
     * Displays the customer's current seller application status and offers to apply when eligible.
     */
    private static void showSellerApplication(User user) {
        try {
            User customer = sellerApplicationService.loadCustomer(user);
            SellerStatus status = customer.getSellerStatus();
            ConsoleUI.title("SELLER APPLICATION");
            System.out.println("Seller application status: " + status);
            if (status == SellerStatus.PENDING) {
                System.out.println("Your application is awaiting admin review.");
                return;
            }

            if (InputHandler.readYesNo("Apply to become a seller? (yes/no): ")) {
                if (sellerApplicationService.submit(customer)) {
                    ConsoleUI.success("Application submitted. Your status is now PENDING.");
                } else {
                    ConsoleUI.error("Your account or application status has changed. Reopen this menu to check it.");
                }
            }
        } catch (IllegalStateException e) {
            ConsoleUI.error(e.getMessage());
        } catch (SQLException e) {
            ConsoleUI.error("Could not process the seller application because of a database error.");
        }
    }
}
