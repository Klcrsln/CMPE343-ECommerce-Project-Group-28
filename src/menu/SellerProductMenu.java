package menu;

import model.Product;
import model.User;
import service.ProductService;
import util.ConsoleUI;
import util.InputHandler;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/**
 * Lets a seller add, update and delete only his or her own products.
 */
final class SellerProductMenu {

    private static final ProductService productService = new ProductService();

    private SellerProductMenu() {
    }

    /**
     * Shows the product management menu.
     *
     * @param seller signed-in seller
     */
    static void show(User seller) {
        while (true) {
            try {
                ConsoleUI.title("MY PRODUCTS");
                List<Product> own = productService.listOwn(seller.getUserId());
                ProductMenu.printTable(own);
                System.out.println();
                ConsoleUI.menuOption(1, "Add product");
                ConsoleUI.menuOption(2, "Update product");
                ConsoleUI.menuOption(3, "Delete product");
                ConsoleUI.menuOption(0, "Back");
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
                        ConsoleUI.error("Invalid choice. Select an option shown above.");
                }
            } catch (SQLException e) {
                ConsoleUI.error("Database error: " + e.getMessage());
                return;
            }
        }
    }

    private static int chooseCategory() throws SQLException {
        Map<Integer, String> categories = productService.categories();
        while (true) {
            for (Map.Entry<Integer, String> e : categories.entrySet()) {
                System.out.println(e.getKey() + ". " + e.getValue());
            }
            int id = InputHandler.readInt("Category ID: ");
            if (categories.containsKey(id)) {
                return id;
            }
            ConsoleUI.error("Choose one of the listed categories.");
        }
    }

    private static String readCondition() {
        while (true) {
            int c = InputHandler.readInt("Condition (1 = NEW, 2 = SECONDHAND): ");
            if (c == 1) {
                return "NEW";
            }
            if (c == 2) {
                return "SECONDHAND";
            }
            ConsoleUI.error("Enter 1 or 2.");
        }
    }

    private static void add(User seller) throws SQLException {
        System.out.println("Add a product (leave the name blank to cancel).");
        String name = InputHandler.readString("Name: ");
        if (name.isEmpty()) {
            return;
        }
        int category = chooseCategory();
        double price = InputHandler.readDouble("Price in TL (without VAT, > 0): ");
        String condition = readCondition();
        double vat = InputHandler.readDouble("VAT rate % (0-100): ");
        int stock = InputHandler.readInt("Stock quantity (>= 0): ");
        try {
            int id = productService.add(seller.getUserId(), category, name, price, condition, vat, stock);
            ConsoleUI.success("Product added with ID " + id + ".");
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
            ConsoleUI.error("You can only update your own products.");
            return;
        }
        System.out.println("Enter new values for " + current.getName() + ".");
        String name = InputHandler.readString("Name [" + current.getName() + "] (blank = keep): ");
        if (name.isEmpty()) {
            name = current.getName();
        }
        int category = chooseCategory();
        double price = InputHandler.readDouble("Price in TL (> 0): ");
        String condition = readCondition();
        double vat = InputHandler.readDouble("VAT rate % (0-100): ");
        int stock = InputHandler.readInt("Stock quantity (>= 0): ");
        try {
            if (productService.update(seller.getUserId(), id, category, name, price, condition, vat, stock)) {
                ConsoleUI.success("Product updated.");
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
        if (InputHandler.readYesNo("Delete \"" + current.getName() + "\"? (yes/no): ")) {
            if (productService.delete(seller.getUserId(), id)) {
                ConsoleUI.success("Product deleted.");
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
