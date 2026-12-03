package menu;

import model.Role;
import model.User;
import util.InputHandler;

/**
 * Routes authenticated users to a menu for their assigned role.
 */
public final class RoleMenu {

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
        boolean loggedIn = true;
        while (loggedIn) {
            System.out.println("\n========== " + title + " ==========");
            System.out.printf("Signed in as: %s %s (%s)%n",
                    user.getName(), user.getSurname(), user.getRole());
            System.out.println("1. Shopping Cart / Checkout");
            System.out.println("0. Log out");

            int choice = InputHandler.readInt("Choose an option: ");
            switch (choice) {
                case 1:
                    CartMenu.show(user.getUserId());
                    break;
                case 0:
                    loggedIn = false;
                    System.out.println("You have been logged out.");
                    break;
                default:
                    System.out.println("Invalid choice. Please select 0 or 1.");
            }
        }
    }
}
