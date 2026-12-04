package menu;

import model.Product;
import model.User;
import service.ProductService;
import util.ConsoleUI;
import util.InputHandler;

import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Seller Inventory Studio: lets an approved seller list, add, update and soft-delete only their own products.
 */
final class SellerProductMenu {

    private static final ProductService productService = new ProductService();

    private SellerProductMenu() {
    }

    /**
     * Shows the seller's product management workspace.
     *
     * @param seller signed-in seller
     */
    static void show(User seller) {
        while (true) {
            try {
                ConsoleUI.page("My Products Studio", "Home > Seller Center > My Products");
                List<Product> own = productService.listOwn(seller.getUserId());
                ProductMenu.printTable(own);

                ConsoleUI.menuGrid(
                        "INVENTORY MANAGEMENT",
                        Arrays.asList(
                                "Add New Product Listing",
                                "Update Existing Product",
                                "Delete Product Listing"
                        ),
                        "Back to Seller Center"
                );

                switch (InputHandler.readInt("Choose an option: ")) {
                    case 1:
                        add(seller);
                        break;
                    case 2:
                        update(seller);
                        break;
                    case 3:
                        delete(seller);
                        break;
                    case 0:
                        return;
                    default:
                        ConsoleUI.error("Invalid choice. Please select 1, 2, 3, or 0.");
                }
            } catch (SQLException e) {
                ConsoleUI.error("Database error: " + e.getMessage());
                InputHandler.waitForEnter();
                return;
            }
        }
    }

    private static int chooseCategory() throws SQLException {
        Map<Integer, String> categories = productService.categories();
        System.out.println();
        while (true) {
            for (Map.Entry<Integer, String> e : categories.entrySet()) {
                ConsoleUI.menuOption(e.getKey(), e.getValue());
            }
            int id = InputHandler.readInt("Select Category ID: ");
            if (categories.containsKey(id)) {
                return id;
            }
            ConsoleUI.error("Please choose one of the listed category IDs.");
        }
    }

    private static String readCondition() {
        System.out.println();
        ConsoleUI.menuOption(1, "NEW (Brand New)");
        ConsoleUI.menuOption(2, "SECONDHAND (Pre-Owned)");
        while (true) {
            int c = InputHandler.readInt("Product Condition (1 or 2): ");
            if (c == 1) {
                return "NEW";
            }
            if (c == 2) {
                return "SECONDHAND";
            }
            ConsoleUI.error("Please enter 1 for NEW or 2 for SECONDHAND.");
        }
    }

    private static void add(User seller) throws SQLException {
        ConsoleUI.section("New Product Listing  (Leave name blank to cancel)");
        String name = InputHandler.readString("Product Name: ");
        if (name.isEmpty()) {
            return;
        }
        int category = chooseCategory();
        double price = InputHandler.readDouble("Unit Price in TL (excl. VAT, > 0): ");
        String condition = readCondition();
        double vat = InputHandler.readDouble("VAT Rate % (0–100): ");
        int stock = InputHandler.readInt("Initial Stock Quantity (>= 0): ");
        try {
            int id = productService.add(seller.getUserId(), category, name, price, condition, vat, stock);
            ConsoleUI.success("Published \"" + name + "\" with Product ID #" + id + "!");
        } catch (IllegalArgumentException e) {
            ConsoleUI.error(e.getMessage());
        }
    }

    private static void update(User seller) throws SQLException {
        int id = InputHandler.readInt("Product ID to update (0 to cancel): ");
        if (id == 0) {
            return;
        }
        Product current = findOwn(seller, id);
        if (current == null) {
            ConsoleUI.error("You can only update your own active products.");
            return;
        }
        ConsoleUI.section("Editing Product #" + id + " — " + current.getName());
        String name = InputHandler.readString("Name [" + current.getName() + "] (blank = keep): ");
        if (name.isEmpty()) {
            name = current.getName();
        }
        int category = chooseCategory();
        double price = InputHandler.readDouble("Price in TL [current: " + current.getPrice() + "] (> 0): ");
        String condition = readCondition();
        double vat = InputHandler.readDouble("VAT Rate % [current: " + current.getVatRate() + "] (0–100): ");
        int stock = InputHandler.readInt("Stock Quantity [current: " + current.getStock() + "] (>= 0): ");
        try {
            if (productService.update(seller.getUserId(), id, category, name, price, condition, vat, stock)) {
                ConsoleUI.success("Product #" + id + " (\"" + name + "\") updated successfully.");
            } else {
                ConsoleUI.error("Product could not be updated.");
            }
        } catch (IllegalArgumentException e) {
            ConsoleUI.error(e.getMessage());
        }
    }

    private static void delete(User seller) throws SQLException {
        int id = InputHandler.readInt("Product ID to delete (0 to cancel): ");
        if (id == 0) {
            return;
        }
        Product current = findOwn(seller, id);
        if (current == null) {
            ConsoleUI.error("You can only delete your own products.");
            return;
        }
        if (InputHandler.readYesNo("Remove \"" + current.getName() + "\" from storefront? (y/n): ")) {
            if (productService.delete(seller.getUserId(), id)) {
                ConsoleUI.success("Product #" + id + " removed from storefront.");
            } else {
                ConsoleUI.error("Product could not be deleted.");
            }
        }
    }

    private static Product findOwn(User seller, int id) throws SQLException {
        for (Product p : productService.listOwn(seller.getUserId())) {
            if (p.getProductId() == id) {
                return p;
            }
        }
        return null;
    }
}
