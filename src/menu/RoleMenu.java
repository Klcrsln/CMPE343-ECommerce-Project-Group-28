package menu;

import model.Role;
import model.SellerStatus;
import model.User;
import service.SellerApplicationService;
import util.InputHandler;

import java.sql.SQLException;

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

        switch (user.getRole()) {
            case CUSTOMER:
                showRoleMenu(user, "CUSTOMER MENU");
                break;
            case SELLER:
                showRoleMenu(user, "SELLER MENU");
                break;
            case ADMIN:
                showRoleMenu(user, "ADMIN MENU");
                break;
            default:
                throw new IllegalStateException("Unsupported user role: " + user.getRole());
        }
    }

    private static void showRoleMenu(User user, String title) {
        boolean customerMenu = user.getRole() == Role.CUSTOMER;
        boolean adminMenu = user.getRole() == Role.ADMIN;
        AccountSettingsMenu accountSettingsMenu = new AccountSettingsMenu();
        boolean loggedIn = true;
        while (loggedIn) {
            System.out.println("\n========== " + title + " ==========");
            System.out.printf("Signed in as: %s %s (%s)%n",
                    user.getName(), user.getSurname(), user.getRole());
            System.out.println("1. Shopping Cart / Checkout");
            if (customerMenu) {
                System.out.println("2. Seller Application");
            } else if (adminMenu) {
                System.out.println("2. Review Seller Applications");
            }
            if (adminMenu) {
                System.out.println("3. Undo My Last Admin Action");
                System.out.println("4. View All Users");
            } else {
                System.out.println("3. Account Settings");
            }
            System.out.println("0. Log out");

            int choice = InputHandler.readInt("Choose an option: ");
            switch (choice) {
                case 1:
                    CartMenu.show(user.getUserId());
                    break;
                case 2:
                    if (customerMenu) {
                        showSellerApplication(user);
                    } else if (adminMenu) {
                        SellerReviewMenu.show(user, sellerApplicationService);
                    } else {
                        System.out.println("Invalid choice. Select an option shown above.");
                    }
                    break;
                case 3:
                    if (adminMenu) {
                        ReportMenu.undoAdminAction(user);
                    } else {
                        user = accountSettingsMenu.show(user);
                    }
                    break;
                case 4:
                    if (adminMenu) {
                        ReportMenu.listUsers();
                    } else {
                        System.out.println("Invalid choice. Select an option shown above.");
                    }
                    break;
                case 0:
                    loggedIn = false;
                    System.out.println("You have been logged out.");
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
