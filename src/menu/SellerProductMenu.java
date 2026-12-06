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

    private static Integer chooseCategory(Integer defaultId) throws SQLException {
        Map<Integer, String> categories = productService.categories();
        System.out.println();
        for (Map.Entry<Integer, String> e : categories.entrySet()) {
            ConsoleUI.menuOption(e.getKey(), e.getValue());
        }
        if (defaultId == null) {
            ConsoleUI.menuOption(0, "Cancel");
        }
        while (true) {
            String prompt = defaultId == null
                    ? "Select Category ID (0 to cancel): "
                    : "Select Category ID [" + defaultId + " = " + categories.get(defaultId) + "] (blank = keep): ";
            String raw = InputHandler.readString(prompt);
            if (raw.isEmpty()) {
                return defaultId;
            }
            if (defaultId == null && "0".equals(raw)) {
                return null;
            }
            if (InputHandler.isStrictInt(raw)) {
                try {
                    int id = Integer.parseInt(raw);
                    if (categories.containsKey(id)) {
                        return id;
                    }
                } catch (NumberFormatException ignored) {
                }
            }
            ConsoleUI.error("Please choose one of the listed category IDs.");
        }
    }

    private static String readCondition(String defaultCondition) {
        System.out.println();
        ConsoleUI.menuOption(1, "NEW (Brand New)");
        ConsoleUI.menuOption(2, "SECONDHAND (Pre-Owned)");
        if (defaultCondition == null) {
            ConsoleUI.menuOption(0, "Cancel");
        }
        while (true) {
            String prompt = defaultCondition == null
                    ? "Product Condition (1 or 2, 0 to cancel): "
                    : "Product Condition (1 = NEW, 2 = SECONDHAND) [current: " + defaultCondition + "] (blank = keep): ";
            String raw = InputHandler.readString(prompt);
            if (raw.isEmpty()) {
                return defaultCondition;
            }
            if (defaultCondition == null && "0".equals(raw)) {
                return null;
            }
            if ("1".equals(raw)) {
                return "NEW";
            }
            if ("2".equals(raw)) {
                return "SECONDHAND";
            }
            ConsoleUI.error("Please enter 1 for NEW or 2 for SECONDHAND.");
        }
    }

    private static Double readValidPrice(Double defaultPrice) {
        while (true) {
            String prompt = defaultPrice == null
                    ? "Unit Price in TL (excl. VAT, > 0, blank to cancel): "
                    : "Price in TL [current: " + String.format("%.2f", defaultPrice) + "] (blank = keep): ";
            String raw = InputHandler.readString(prompt).replace(',', '.');
            if (raw.isEmpty()) {
                return defaultPrice;
            }
            if (InputHandler.isStrictDecimal(raw)) {
                try {
                    double val = Double.parseDouble(raw);
                    if (!Double.isNaN(val) && !Double.isInfinite(val) && val >= 0.01 && val <= 99999999.99) {
                        return val;
                    }
                } catch (NumberFormatException ignored) {
                }
            }
            ConsoleUI.error("Price must be a valid number between 0.01 and 99,999,999.99 TL.");
        }
    }

    private static Double readValidVat(Double defaultVat) {
        while (true) {
            String prompt = defaultVat == null
                    ? "VAT Rate % (0–100, blank to cancel): "
                    : "VAT Rate % [current: " + defaultVat + "] (blank = keep): ";
            String raw = InputHandler.readString(prompt).replace(',', '.');
            if (raw.isEmpty()) {
                return defaultVat;
            }
            if (InputHandler.isStrictDecimal(raw)) {
                try {
                    double val = Double.parseDouble(raw);
                    if (!Double.isNaN(val) && !Double.isInfinite(val) && val >= 0 && val <= 100) {
                        return val;
                    }
                } catch (NumberFormatException ignored) {
                }
            }
            ConsoleUI.error("VAT rate must be between 0 and 100.");
        }
    }

    private static Integer readValidStock(Integer defaultStock) {
        while (true) {
            String prompt = defaultStock == null
                    ? "Stock Quantity (>= 0, blank to cancel): "
                    : "Stock Quantity [current: " + defaultStock + "] (blank = keep): ";
            String raw = InputHandler.readString(prompt);
            if (raw.isEmpty()) {
                return defaultStock;
            }
            if (InputHandler.isStrictInt(raw)) {
                try {
                    int val = Integer.parseInt(raw);
                    if (val >= 0) {
                        return val;
                    }
                } catch (NumberFormatException ignored) {
                }
            }
            ConsoleUI.error("Stock must be a non-negative integer (0 or more).");
        }
    }

    private static void add(User seller) throws SQLException {
        ConsoleUI.page("Add New Product", "Home > Seller Center > My Products > Add");
        ConsoleUI.section("New Product Listing  (Leave any field blank or enter 0 to cancel)");
        String name;
        while (true) {
            name = InputHandler.readString("Product Name: ");
            if (name.isEmpty()) {
                return;
            }
            if (name.length() <= 150) {
                break;
            }
            ConsoleUI.error("Product name must be at most 150 characters.");
        }
        Integer category = chooseCategory(null);
        if (category == null) {
            return;
        }
        Double price = readValidPrice(null);
        if (price == null) {
            return;
        }
        String condition = readCondition(null);
        if (condition == null) {
            return;
        }
        Double vat = readValidVat(null);
        if (vat == null) {
            return;
        }
        Integer stock = readValidStock(null);
        if (stock == null) {
            return;
        }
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
        ConsoleUI.page("Edit Product #" + id, "Home > Seller Center > My Products > Edit");
        ConsoleUI.section("Editing Product #" + id + " — " + current.getName());
        String name;
        while (true) {
            name = InputHandler.readString("Name [" + current.getName() + "] (blank = keep): ");
            if (name.isEmpty()) {
                name = current.getName();
                break;
            }
            if (name.length() <= 150) {
                break;
            }
            ConsoleUI.error("Product name must be at most 150 characters.");
        }
        int category = chooseCategory(current.getCategoryId());
        double price = readValidPrice(current.getPrice().doubleValue());
        String condition = readCondition(current.getCondition());
        double vat = readValidVat(current.getVatRate().doubleValue());
        int stock = readValidStock(current.getStock());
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
