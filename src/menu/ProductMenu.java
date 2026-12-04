package menu;

import model.Product;
import model.User;
import service.CartService;
import service.ProductService;
import util.ConsoleUI;
import util.InputHandler;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/**
 * Product catalogue for customers: search, sort, filter, add to cart and rate purchased products.
 */
final class ProductMenu {

    private static final ProductService productService = new ProductService();
    private static final CartService cartService = new CartService();

    private ProductMenu() {
    }

    /**
     * Prints a list of products as an aligned, readable table.
     *
     * @param products products to show
     */
    static void printTable(List<Product> products) {
        String divider = "─".repeat(122);
        System.out.println(ConsoleUI.CYAN + divider + ConsoleUI.RESET);
        System.out.println(ConsoleUI.CYAN + ConsoleUI.BOLD
                + ConsoleUI.fit("ID", 4) + " │ "
                + ConsoleUI.fit("Name", 27) + " │ "
                + ConsoleUI.fit("Category", 21) + " │ "
                + ConsoleUI.fit("Cond.", 10) + " │ "
                + ConsoleUI.fit("Price", 11) + " │ "
                + ConsoleUI.fit("VAT", 4) + " │ "
                + ConsoleUI.fit("Rating", 9) + " │ "
                + ConsoleUI.fit("Stock", 5) + " │ "
                + "Seller"
                + ConsoleUI.RESET);
        System.out.println(ConsoleUI.CYAN + divider + ConsoleUI.RESET);

        if (products.isEmpty()) {
            System.out.println("  No products found.");
        } else {
            for (Product p : products) {
                String rating = p.getRatingCount() == 0 ? "-" : p.getRatingAvg() + " (" + p.getRatingCount() + ")";
                String stockText = ConsoleUI.fit(String.valueOf(p.getStock()), 5);
                if (p.getStock() == 0) {
                    stockText = ConsoleUI.RED + stockText + ConsoleUI.RESET;
                }
                System.out.println(ConsoleUI.YELLOW + ConsoleUI.fit(String.valueOf(p.getProductId()), 4) + ConsoleUI.RESET + " │ "
                        + ConsoleUI.fit(p.getName() + (p.isActive() ? "" : " [DELETED]"), 27) + " │ "
                        + ConsoleUI.fit(p.getCategoryName(), 21) + " │ "
                        + ConsoleUI.fit(p.getCondition(), 10) + " │ "
                        + ConsoleUI.GREEN + ConsoleUI.fit(String.format("%.2f TL", p.getPrice()), 11) + ConsoleUI.RESET + " │ "
                        + ConsoleUI.fit("%" + p.getVatRate().stripTrailingZeros().toPlainString(), 4) + " │ "
                        + ConsoleUI.fit(rating, 9) + " │ "
                        + stockText + " │ "
                        + p.getSellerName());
            }
        }
        System.out.println(ConsoleUI.CYAN + divider + ConsoleUI.RESET);
        System.out.println("  Total: " + products.size() + " product(s).");
    }

    /**
     * Runs the browse/search/sort menu until the user goes back.
     *
     * @param user signed-in user
     */
    static void show(User user) {
        String term = "";
        String sortField = "name";
        boolean ascending = true;
        Integer categoryId = null;

        while (true) {
            try {
                ConsoleUI.title("PRODUCTS");
                List<Product> products = productService.browse(term, sortField, ascending, categoryId);
                String catLabel = categoryId == null ? "All" : productService.categories().get(categoryId);
                String searchLabel = term.isEmpty() ? "All" : "\"" + term + "\"";
                System.out.println(ConsoleUI.YELLOW + "  Filter:" + ConsoleUI.RESET
                        + " Search: " + searchLabel
                        + "  |  Category: " + catLabel
                        + "  |  Sort: " + sortField + " (" + (ascending ? "asc" : "desc") + ")");
                printTable(products);

                System.out.println();
                ConsoleUI.menuOption(1, "Search by name");
                ConsoleUI.menuOption(2, "Filter by category");
                ConsoleUI.menuOption(3, "Sort products");
                ConsoleUI.menuOption(4, "Clear filters");
                ConsoleUI.menuOption(5, "Add product to cart");
                ConsoleUI.menuOption(6, "Rate a purchased product");
                ConsoleUI.menuOption(0, "Back");

                switch (InputHandler.readInt("Choose an option: ")) {
                    case 1:
                        term = InputHandler.readString("Name contains (blank = all): ");
                        break;
                    case 2:
                        categoryId = chooseCategory();
                        break;
                    case 3:
                        System.out.println();
                        ConsoleUI.menuOption(1, "Name");
                        ConsoleUI.menuOption(2, "Price");
                        ConsoleUI.menuOption(3, "Rating");
                        ConsoleUI.menuOption(4, "Stock");
                        int f = InputHandler.readInt("Sort field: ");
                        if (f < 1 || f > 4) {
                            ConsoleUI.error("Choose 1-4.");
                            break;
                        }
                        sortField = new String[]{"name", "price", "rating", "stock"}[f - 1];
                        System.out.println();
                        ConsoleUI.menuOption(1, "Ascending");
                        ConsoleUI.menuOption(2, "Descending");
                        ascending = InputHandler.readInt("Order: ") != 2;
                        break;
                    case 4:
                        term = "";
                        categoryId = null;
                        sortField = "name";
                        ascending = true;
                        break;
                    case 5:
                        addToCart(user);
                        break;
                    case 6:
                        rate(user);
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

    private static Integer chooseCategory() throws SQLException {
        Map<Integer, String> categories = productService.categories();
        System.out.println();
        for (Map.Entry<Integer, String> e : categories.entrySet()) {
            ConsoleUI.menuOption(e.getKey(), e.getValue());
        }
        ConsoleUI.menuOption(0, "All categories");
        int id = InputHandler.readInt("Category ID: ");
        if (id == 0) {
            return null;
        }
        if (!categories.containsKey(id)) {
            ConsoleUI.error("Unknown category. Showing all.");
            return null;
        }
        return id;
    }

    private static void addToCart(User user) {
        int id = InputHandler.readInt("Product ID (0 to cancel): ");
        if (id == 0) {
            return;
        }
        int qty = InputHandler.readInt("Quantity: ");
        try {
            cartService.addToCart(user.getUserId(), id, qty);
            ConsoleUI.success("Added to cart.");
        } catch (Exception e) {
            ConsoleUI.error(e.getMessage());
        }
    }

    private static void rate(User user) {
        int id = InputHandler.readInt("Product ID to rate (0 to cancel): ");
        if (id == 0) {
            return;
        }
        int score = InputHandler.readInt("Score (1-5): ");
        String comment = InputHandler.readString("Comment (optional): ");
        try {
            if (productService.rate(user.getUserId(), id, score, comment)) {
                ConsoleUI.success("Thank you! Your rating was saved.");
            } else {
                ConsoleUI.error("You can only rate products you have purchased.");
            }
        } catch (IllegalArgumentException e) {
            ConsoleUI.error(e.getMessage());
        } catch (SQLException e) {
            ConsoleUI.error("Could not save the rating: " + e.getMessage());
        }
    }
}
