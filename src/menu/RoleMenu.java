package menu;

import dao.UserDAO;
import model.Role;
import model.SellerStatus;
import model.User;
import service.SellerApplicationService;
import util.ConsoleUI;
import util.InputHandler;

import java.sql.SQLException;
import java.util.List;

/**
 * Displays the authenticated user's dashboard hub using polymorphic {@link User} behavior.
 */
public final class RoleMenu {

    private static final SellerApplicationService sellerApplicationService = new SellerApplicationService();
    private static final UserDAO userDAO = new UserDAO();

    private RoleMenu() {
    }

    /**
     * Displays the dashboard for the authenticated user's role until sign-out is selected.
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
            try {
                User latest = userDAO.findById(user.getUserId());
                if (latest == null) {
                    ConsoleUI.error("Your account could not be found. Signing out.");
                    break;
                }
                user = latest;
                ConsoleUI.setCurrentUser(user);
            } catch (SQLException ignored) {
            }
            List<String> options = user.getMenuOptions();
            String hubName = hubLabel(user.getRole());
            ConsoleUI.page(user.getMenuTitle(), "Home > " + hubName);
            renderAccountSummaryStrip(user);

            ConsoleUI.menuGrid(user.getMenuTitle() + " — QUICK NAVIGATION", options, "Sign Out");

            int choice = InputHandler.readInt("Choose an option: ");
            if (choice == 0) {
                loggedIn = false;
                ConsoleUI.info("You have signed out of your account.");
                continue;
            }
            if (choice < 0 || choice > options.size()) {
                ConsoleUI.error("Invalid choice. Please select an option between 0 and " + options.size() + ".");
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
                case "Revoke Seller Role":
                    SellerReviewMenu.showRevoke(user, sellerApplicationService);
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

    private static void renderAccountSummaryStrip(User user) {
        int inner = ConsoleUI.PAGE_WIDTH - 2;
        String left = "  Account: " + ConsoleUI.BOLD + user.getFullName() + ConsoleUI.RESET
                + ConsoleUI.MUTED + " (@" + user.getUsername() + " • " + user.getEmail() + ")" + ConsoleUI.RESET;

        String right;
        if (user.getRole() == Role.CUSTOMER && user.getSellerStatus() != SellerStatus.NONE) {
            String stCol = user.getSellerStatus() == SellerStatus.PENDING ? ConsoleUI.YELLOW : ConsoleUI.RED;
            right = "Seller Application: " + stCol + ConsoleUI.BOLD + user.getSellerStatus() + ConsoleUI.RESET + "  ";
        } else if (user.getRole() == Role.SELLER) {
            right = ConsoleUI.MAGENTA + "★ Verified Marketplace Seller  " + ConsoleUI.RESET;
        } else if (user.getRole() == Role.ADMIN) {
            right = ConsoleUI.RED + "✦ System Administrator Access  " + ConsoleUI.RESET;
        } else {
            right = ConsoleUI.GREEN + "✦ Free Shipping Over 500 TL  " + ConsoleUI.RESET;
        }

        System.out.println(ConsoleUI.MUTED + "┌" + "─".repeat(inner) + "┐" + ConsoleUI.RESET);
        System.out.println(ConsoleUI.MUTED + "│" + ConsoleUI.RESET
                + ConsoleUI.splitRow(left, right, inner)
                + ConsoleUI.MUTED + "│" + ConsoleUI.RESET);
        System.out.println(ConsoleUI.MUTED + "└" + "─".repeat(inner) + "┘" + ConsoleUI.RESET);
    }

    private static String hubLabel(Role role) {
        if (role == Role.ADMIN) {
            return "Admin Panel";
        }
        if (role == Role.SELLER) {
            return "Seller Center";
        }
        return "Storefront";
    }

    /**
     * Displays the customer's current seller application status and offers to apply when eligible.
     */
    private static void showSellerApplication(User user) {
        try {
            User customer = sellerApplicationService.loadCustomer(user);
            user.setSellerStatus(customer.getSellerStatus());
            SellerStatus status = customer.getSellerStatus();

            ConsoleUI.page("Seller Partnership", "Home > Storefront > Seller Application");
            int inner = ConsoleUI.PAGE_WIDTH - 2;
            String badgeColor = status == SellerStatus.PENDING ? ConsoleUI.YELLOW
                    : (status == SellerStatus.REJECTED ? ConsoleUI.RED : ConsoleUI.CYAN);

            System.out.println(ConsoleUI.MUTED + "┌─ " + ConsoleUI.CYAN + ConsoleUI.BOLD
                    + "SELL ON HEPSITREND " + ConsoleUI.RESET + ConsoleUI.MUTED + "─".repeat(inner - 21) + "┐" + ConsoleUI.RESET);
            System.out.println(ConsoleUI.MUTED + "│" + ConsoleUI.RESET
                    + ConsoleUI.fit("  Current Application Status : " + badgeColor + ConsoleUI.BOLD + "[" + status + "]" + ConsoleUI.RESET, inner)
                    + ConsoleUI.MUTED + "│" + ConsoleUI.RESET);
            System.out.println(ConsoleUI.MUTED + "│" + ConsoleUI.RESET
                    + ConsoleUI.fit("  Benefits                   : List NEW or SECONDHAND products, track live sales & revenue metrics.", inner)
                    + ConsoleUI.MUTED + "│" + ConsoleUI.RESET);
            System.out.println(ConsoleUI.MUTED + "└" + "─".repeat(inner) + "┘" + ConsoleUI.RESET);
            System.out.println();

            if (status == SellerStatus.PENDING) {
                ConsoleUI.info("Your seller application is currently under review by an administrator.");
                InputHandler.waitForEnter();
                return;
            }

            if (InputHandler.readYesNo("Submit an application to become a verified seller? (y/n): ")) {
                if (sellerApplicationService.submit(customer)) {
                    user.setSellerStatus(SellerStatus.PENDING);
                    ConsoleUI.success("Application submitted! Your status is now PENDING admin review.");
                } else {
                    ConsoleUI.error("Your account or application status changed. Please reopen this page to check.");
                }
            }
        } catch (IllegalStateException e) {
            ConsoleUI.error(e.getMessage());
            InputHandler.waitForEnter();
        } catch (SQLException e) {
            ConsoleUI.error("Could not process the seller application due to a database error.");
            InputHandler.waitForEnter();
        }
    }
}
