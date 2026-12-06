package menu;

import model.Product;
import model.Rating;
import model.User;
import service.CartService;
import service.ProductService;
import util.ConsoleUI;
import util.InputHandler;

import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Storefront product catalogue: search bar, category filter, sorting, pagination, cart addition and product ratings.
 */
final class ProductMenu {

    private static final int PAGE_SIZE = 12;
    private static final ProductService productService = new ProductService();
    private static final CartService cartService = new CartService();

    private ProductMenu() {
    }

    /**
     * Prints a full list of products as a website-style data table (used by seller and admin views).
     *
     * @param products products to show
     */
    static void printTable(List<Product> products) {
        printTableSlice(products, 0, products.size(), 1, 1);
    }

    private static void printTableSlice(List<Product> allProducts, int fromIdx, int toIdx, int currentPage, int totalPages) {
        int inner = ConsoleUI.PAGE_WIDTH - 2;
        String topBorder = ConsoleUI.MUTED + "┌" + "─".repeat(inner) + "┐" + ConsoleUI.RESET;
        String midBorder = ConsoleUI.MUTED + "├" + "─".repeat(inner) + "┤" + ConsoleUI.RESET;
        String botBorder = ConsoleUI.MUTED + "└" + "─".repeat(inner) + "┘" + ConsoleUI.RESET;

        System.out.println(topBorder);
        String header = " "
                + ConsoleUI.fit("ID", 4) + " │ "
                + ConsoleUI.fit("Product Name", 24) + " │ "
                + ConsoleUI.fit("Category", 19) + " │ "
                + ConsoleUI.fit("Cond.", 8) + " │ "
                + ConsoleUI.fitRight("Price", 10) + " │ "
                + ConsoleUI.fit("VAT", 3) + " │ "
                + ConsoleUI.fit("Rating", 13) + " │ "
                + ConsoleUI.fit("Stock", 7) + " │ "
                + ConsoleUI.fit("Seller", 9);
        System.out.println(ConsoleUI.MUTED + "│" + ConsoleUI.RESET
                + ConsoleUI.CYAN + ConsoleUI.BOLD + ConsoleUI.fit(header, inner) + ConsoleUI.RESET
                + ConsoleUI.MUTED + "│" + ConsoleUI.RESET);
        System.out.println(midBorder);

        if (allProducts.isEmpty()) {
            System.out.println(ConsoleUI.MUTED + "│" + ConsoleUI.RESET
                    + ConsoleUI.center(ConsoleUI.YELLOW + "No matching products found. Try clearing your filters." + ConsoleUI.RESET, inner)
                    + ConsoleUI.MUTED + "│" + ConsoleUI.RESET);
        } else {
            for (int i = fromIdx; i < toIdx; i++) {
                Product p = allProducts.get(i);
                String idCell = ConsoleUI.BRAND + ConsoleUI.BOLD + ConsoleUI.fit("#" + p.getProductId(), 4) + ConsoleUI.RESET;
                String rawName = p.getName() + (p.isActive() ? "" : " [DELETED]");
                String nameCell = p.isActive()
                        ? ConsoleUI.BOLD + ConsoleUI.fit(rawName, 24) + ConsoleUI.RESET
                        : ConsoleUI.RED + ConsoleUI.fit(rawName, 24) + ConsoleUI.RESET;
                String catCell = ConsoleUI.fit(p.getCategoryName(), 19);
                String condBadge = "NEW".equalsIgnoreCase(p.getCondition())
                        ? ConsoleUI.CYAN + ConsoleUI.fit("NEW", 8) + ConsoleUI.RESET
                        : ConsoleUI.YELLOW + ConsoleUI.fit("2ND HAND", 8) + ConsoleUI.RESET;
                String priceCell = ConsoleUI.GREEN + ConsoleUI.BOLD
                        + ConsoleUI.fitRight(String.format("%.2f TL", p.getPrice()), 10) + ConsoleUI.RESET;
                String vatCell = ConsoleUI.MUTED
                        + ConsoleUI.fit("%" + p.getVatRate().stripTrailingZeros().toPlainString(), 3) + ConsoleUI.RESET;
                String ratingCell = ConsoleUI.stars(p.getRatingAvg(), p.getRatingCount());

                String stockCell;
                if (p.getStock() <= 0) {
                    stockCell = ConsoleUI.RED + ConsoleUI.BOLD + ConsoleUI.fit("OUT", 7) + ConsoleUI.RESET;
                } else if (p.getStock() <= 3) {
                    stockCell = ConsoleUI.YELLOW + ConsoleUI.BOLD + ConsoleUI.fit("Low:" + p.getStock(), 7) + ConsoleUI.RESET;
                } else {
                    stockCell = ConsoleUI.GREEN + ConsoleUI.fit(p.getStock() + " pcs", 7) + ConsoleUI.RESET;
                }

                String sellerCell = ConsoleUI.fit(p.getSellerName(), 9);

                String row = " " + idCell
                        + ConsoleUI.MUTED + " │ " + ConsoleUI.RESET + nameCell
                        + ConsoleUI.MUTED + " │ " + ConsoleUI.RESET + catCell
                        + ConsoleUI.MUTED + " │ " + ConsoleUI.RESET + condBadge
                        + ConsoleUI.MUTED + " │ " + ConsoleUI.RESET + priceCell
                        + ConsoleUI.MUTED + " │ " + ConsoleUI.RESET + vatCell
                        + ConsoleUI.MUTED + " │ " + ConsoleUI.RESET + ratingCell
                        + ConsoleUI.MUTED + " │ " + ConsoleUI.RESET + stockCell
                        + ConsoleUI.MUTED + " │ " + ConsoleUI.RESET + sellerCell;
                System.out.println(ConsoleUI.MUTED + "│" + ConsoleUI.RESET
                        + ConsoleUI.fit(row, inner)
                        + ConsoleUI.MUTED + "│" + ConsoleUI.RESET);
            }
        }

        System.out.println(midBorder);
        String countInfo = allProducts.isEmpty()
                ? "  Showing 0 products"
                : String.format("  Showing %d–%d of %d product(s)", fromIdx + 1, toIdx, allProducts.size());
        String pageInfo = totalPages > 1
                ? ConsoleUI.BRAND + ConsoleUI.BOLD + "« [9] Prev" + ConsoleUI.RESET
                + ConsoleUI.MUTED + "   Page " + currentPage + " / " + totalPages + "   " + ConsoleUI.RESET
                + ConsoleUI.BRAND + ConsoleUI.BOLD + "Next [8] »  " + ConsoleUI.RESET
                : ConsoleUI.MUTED + "Page 1 / 1  " + ConsoleUI.RESET;
        System.out.println(ConsoleUI.MUTED + "│" + ConsoleUI.RESET
                + ConsoleUI.splitRow(countInfo, pageInfo, inner)
                + ConsoleUI.MUTED + "│" + ConsoleUI.RESET);
        System.out.println(botBorder);
    }

    /**
     * Runs the interactive storefront product catalogue with filtering, sorting and pagination.
     *
     * @param user signed-in user
     */
    static void show(User user) {
        String term = "";
        String sortField = "name";
        boolean ascending = true;
        Integer categoryId = null;
        int currentPage = 1;

        while (true) {
            try {
                ConsoleUI.page("Product Catalogue", "Home > Storefront > Products");
                List<Product> products = productService.browse(term, sortField, ascending, categoryId);

                int totalPages = Math.max(1, (products.size() + PAGE_SIZE - 1) / PAGE_SIZE);
                if (currentPage > totalPages) {
                    currentPage = totalPages;
                }
                int fromIdx = (currentPage - 1) * PAGE_SIZE;
                int toIdx = Math.min(fromIdx + PAGE_SIZE, products.size());

                String catLabel = categoryId == null ? "All Categories" : productService.categories().get(categoryId);
                String searchLabel = term.isEmpty() ? "All Products" : "\"" + term + "\"";
                String sortArrow = ascending ? "↑ Asc" : "↓ Desc";
                renderFilterBar(searchLabel, catLabel, sortField + " (" + sortArrow + ")");

                printTableSlice(products, fromIdx, toIdx, currentPage, totalPages);

                List<String> actions = new ArrayList<>(Arrays.asList(
                        "Search by Product Name",
                        "Filter by Category",
                        "Sort Products",
                        "Reset All Filters",
                        "Add Product to Cart",
                        "Rate a Purchased Product",
                        "View Product Reviews"
                ));
                if (totalPages > 1) {
                    actions.add("Next Page (" + currentPage + "/" + totalPages + ")");
                    actions.add("Previous Page");
                }
                ConsoleUI.menuGrid("CATALOGUE TOOLBAR", actions, "Back to Dashboard");

                int choice = InputHandler.readInt("Choose an option: ");
                switch (choice) {
                    case 1:
                        term = InputHandler.readString("Search keyword (leave blank for all): ");
                        currentPage = 1;
                        break;
                    case 2:
                        categoryId = chooseCategory();
                        currentPage = 1;
                        break;
                    case 3:
                        String[] chosenSort = chooseSort(sortField, ascending);
                        if (chosenSort != null) {
                            sortField = chosenSort[0];
                            ascending = Boolean.parseBoolean(chosenSort[1]);
                            currentPage = 1;
                        }
                        break;
                    case 4:
                        term = "";
                        categoryId = null;
                        sortField = "name";
                        ascending = true;
                        currentPage = 1;
                        ConsoleUI.info("Filters cleared — showing all active products.");
                        break;
                    case 5:
                        addToCart(user);
                        break;
                    case 6:
                        rate(user);
                        break;
                    case 7:
                        viewReviews();
                        break;
                    case 8:
                        if (totalPages > 1) {
                            currentPage = currentPage < totalPages ? currentPage + 1 : 1;
                        } else {
                            ConsoleUI.error("Invalid choice. Select an option shown above.");
                        }
                        break;
                    case 9:
                        if (totalPages > 1) {
                            currentPage = currentPage > 1 ? currentPage - 1 : totalPages;
                        } else {
                            ConsoleUI.error("Invalid choice. Select an option shown above.");
                        }
                        break;
                    case 0:
                        return;
                    default:
                        ConsoleUI.error("Invalid choice. Select an option shown above.");
                }
            } catch (SQLException e) {
                ConsoleUI.error("Database error: " + e.getMessage());
                InputHandler.waitForEnter();
                return;
            }
        }
    }

    private static void renderFilterBar(String search, String category, String sort) {
        int inner = ConsoleUI.PAGE_WIDTH - 2;
        String filters = "  " + ConsoleUI.MUTED + "Search:" + ConsoleUI.RESET + " " + ConsoleUI.BOLD + search + ConsoleUI.RESET
                + ConsoleUI.MUTED + "   │   Category:" + ConsoleUI.RESET + " " + ConsoleUI.CYAN + category + ConsoleUI.RESET
                + ConsoleUI.MUTED + "   │   Sort:" + ConsoleUI.RESET + " " + ConsoleUI.YELLOW + sort + ConsoleUI.RESET;
        String tip = ConsoleUI.MUTED + "Tip: Enter any Product #ID in [5] to add directly  " + ConsoleUI.RESET;

        System.out.println(ConsoleUI.MUTED + "┌" + "─".repeat(inner) + "┐" + ConsoleUI.RESET);
        System.out.println(ConsoleUI.MUTED + "│" + ConsoleUI.RESET
                + ConsoleUI.splitRow(filters, tip, inner)
                + ConsoleUI.MUTED + "│" + ConsoleUI.RESET);
        System.out.println(ConsoleUI.MUTED + "└" + "─".repeat(inner) + "┘" + ConsoleUI.RESET);
    }

    private static String[] chooseSort(String currentField, boolean currentAsc) {
        ConsoleUI.page("Sort Products", "Home > Storefront > Products > Sort");
        System.out.println();
        ConsoleUI.menuOption(1, "Name");
        ConsoleUI.menuOption(2, "Price");
        ConsoleUI.menuOption(3, "Rating");
        ConsoleUI.menuOption(4, "Stock");
        ConsoleUI.menuOption(0, "Cancel");

        int f;
        while (true) {
            f = InputHandler.readInt("Sort by field (1–4, or 0 to cancel): ");
            if (f == 0) {
                return null;
            }
            if (f >= 1 && f <= 4) {
                break;
            }
            ConsoleUI.error("Invalid choice! Please select 1–4 (or 0 to cancel).");
        }

        String field = new String[]{"name", "price", "rating", "stock"}[f - 1];
        System.out.println();
        ConsoleUI.menuOption(1, "Ascending (Low → High / A → Z)");
        ConsoleUI.menuOption(2, "Descending (High → Low / Z → A)");
        ConsoleUI.menuOption(0, "Cancel");

        while (true) {
            int dir = InputHandler.readInt("Sort direction (1 or 2, or 0 to cancel): ");
            if (dir == 0) {
                return null;
            }
            if (dir == 1 || dir == 2) {
                return new String[]{field, String.valueOf(dir == 1)};
            }
            ConsoleUI.error("Invalid sort direction! Please enter 1 (Ascending), 2 (Descending), or 0 (Cancel).");
        }
    }

    private static Integer chooseCategory() throws SQLException {
        ConsoleUI.page("Filter by Category", "Home > Storefront > Products > Category");
        Map<Integer, String> categories = productService.categories();
        System.out.println();
        for (Map.Entry<Integer, String> e : categories.entrySet()) {
            ConsoleUI.menuOption(e.getKey(), e.getValue());
        }
        ConsoleUI.menuOption(0, "All Categories");
        int id = InputHandler.readInt("Select Category ID: ");
        if (id == 0) {
            return null;
        }
        if (!categories.containsKey(id)) {
            ConsoleUI.error("Unknown category ID. Showing all categories.");
            return null;
        }
        return id;
    }

    private static void addToCart(User user) {
        int id = InputHandler.readInt("Product ID to add (0 to cancel): ");
        if (id == 0) {
            return;
        }
        if (id < 0) {
            ConsoleUI.error("Please enter a valid positive Product ID.");
            return;
        }
        try {
            Product product = productService.findActiveById(id);
            if (product == null) {
                ConsoleUI.error("Product #" + id + " was not found or is no longer available.");
                return;
            }
            if (product.getSellerId() == user.getUserId()) {
                ConsoleUI.error("You cannot purchase your own product.");
                return;
            }
            if (product.getStock() <= 0) {
                ConsoleUI.error("\"" + product.getName() + "\" is currently out of stock.");
                return;
            }
            int qty;
            while (true) {
                qty = InputHandler.readInt(
                        "Quantity for \"" + product.getName() + "\" (available: " + product.getStock() + ", 0 to cancel): ");
                if (qty == 0) {
                    return;
                }
                if (qty > 0) {
                    break;
                }
                ConsoleUI.error("Please enter a positive quantity (or 0 to cancel).");
            }
            cartService.addToCart(user.getUserId(), id, qty);
            ConsoleUI.success("Added " + qty + "x \"" + product.getName() + "\" (#" + id + ") to your shopping cart!");
        } catch (Exception e) {
            ConsoleUI.error(e.getMessage());
        }
    }

    private static void rate(User user) {
        try {
            List<String[]> purchased = productService.getPurchasedRateableProducts(user.getUserId());
            if (purchased.isEmpty()) {
                ConsoleUI.error("You have no purchased active products available to rate yet.");
                return;
            }
            ConsoleUI.page("Rate a Purchased Product", "Home > Storefront > Products > Rate");
            int inner = ConsoleUI.PAGE_WIDTH - 2;
            System.out.println(ConsoleUI.MUTED + "┌─ " + ConsoleUI.CYAN + ConsoleUI.BOLD
                    + "YOUR PURCHASED PRODUCTS " + ConsoleUI.RESET
                    + ConsoleUI.MUTED + "─".repeat(inner - 25) + "┐" + ConsoleUI.RESET);
            for (String[] row : purchased) {
                String status = row[3] == null
                        ? ConsoleUI.MUTED + "[Not rated yet]  " + ConsoleUI.RESET
                        : ConsoleUI.YELLOW + "★ Your rating: " + row[3] + "/5  " + ConsoleUI.RESET;
                String left = "  " + ConsoleUI.BRAND + ConsoleUI.BOLD + ConsoleUI.fit("#" + row[0], 6) + ConsoleUI.RESET
                        + " │ " + ConsoleUI.BOLD + ConsoleUI.fit(row[1], 40) + ConsoleUI.RESET
                        + ConsoleUI.MUTED + " │ " + ConsoleUI.CYAN + row[2] + ConsoleUI.RESET;
                System.out.println(ConsoleUI.MUTED + "│" + ConsoleUI.RESET
                        + ConsoleUI.splitRow(left, status, inner)
                        + ConsoleUI.MUTED + "│" + ConsoleUI.RESET);
            }
            System.out.println(ConsoleUI.MUTED + "└" + "─".repeat(inner) + "┘" + ConsoleUI.RESET);
            System.out.println();

            int id = InputHandler.readInt("Purchased Product ID to rate (0 to cancel): ");
            if (id == 0) {
                return;
            }
            if (id < 0) {
                ConsoleUI.error("Please enter a valid positive Product ID.");
                return;
            }
            if (productService.findActiveById(id) == null) {
                ConsoleUI.error("Product #" + id + " was not found or is no longer available.");
                return;
            }
            if (!productService.hasPurchased(user.getUserId(), id)) {
                ConsoleUI.error("You have not purchased Product #" + id + ". You can only rate purchased products.");
                return;
            }
            int score;
            while (true) {
                score = InputHandler.readInt("Star Rating (1–5, or 0 to cancel): ");
                if (score == 0) {
                    return;
                }
                if (score >= 1 && score <= 5) {
                    break;
                }
                ConsoleUI.error("Rating must be between 1 and 5.");
            }
            String comment;
            while (true) {
                comment = InputHandler.readString("Written Review (optional, max 500 chars, Enter to skip): ");
                if (comment.length() <= 500) {
                    break;
                }
                ConsoleUI.error("Comment can be at most 500 characters.");
            }
            if (productService.rate(user.getUserId(), id, score, comment)) {
                ConsoleUI.success("Thank you! Your " + score + "-star review has been published.");
            } else {
                ConsoleUI.error("You cannot review this product (only active products bought from other sellers can be rated).");
            }
        } catch (IllegalArgumentException e) {
            ConsoleUI.error(e.getMessage());
        } catch (SQLException e) {
            ConsoleUI.error("Could not save the rating: " + e.getMessage());
        }
    }

    private static void viewReviews() {
        int id = InputHandler.readInt("Product ID to view reviews (0 to cancel): ");
        if (id == 0) {
            return;
        }
        if (id < 0) {
            ConsoleUI.error("Please enter a valid positive Product ID.");
            return;
        }
        try {
            Product product = productService.findActiveById(id);
            if (product == null) {
                ConsoleUI.error("Product #" + id + " was not found or is no longer available.");
                return;
            }
            List<Rating> reviews = productService.getReviews(id);
            ConsoleUI.page("Product Reviews", "Home > Storefront > Products > Reviews");

            int inner = ConsoleUI.PAGE_WIDTH - 2;
            String summaryLeft = "  " + ConsoleUI.BRAND + ConsoleUI.BOLD + "#" + product.getProductId() + " "
                    + ConsoleUI.RESET + ConsoleUI.BOLD + product.getName() + ConsoleUI.RESET
                    + ConsoleUI.MUTED + "  │  " + ConsoleUI.CYAN + product.getCategoryName() + ConsoleUI.RESET;
            String summaryRight = ConsoleUI.stars(product.getRatingAvg(), product.getRatingCount())
                    + ConsoleUI.MUTED + "  │  " + ConsoleUI.GREEN + ConsoleUI.BOLD
                    + String.format("%.2f TL", product.getPrice()) + "  " + ConsoleUI.RESET;
            System.out.println(ConsoleUI.MUTED + "┌" + "─".repeat(inner) + "┐" + ConsoleUI.RESET);
            System.out.println(ConsoleUI.MUTED + "│" + ConsoleUI.RESET
                    + ConsoleUI.splitRow(summaryLeft, summaryRight, inner)
                    + ConsoleUI.MUTED + "│" + ConsoleUI.RESET);
            System.out.println(ConsoleUI.MUTED + "└" + "─".repeat(inner) + "┘" + ConsoleUI.RESET);
            System.out.println();

            if (reviews.isEmpty()) {
                ConsoleUI.emptyState(
                        "No customer reviews yet for \"" + product.getName() + "\".",
                        "Customers who have purchased this product can leave a 1-5 star review from [6] Rate a Purchased Product."
                );
            } else {
                DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
                for (Rating r : reviews) {
                    int score = Math.max(1, Math.min(5, r.getScore()));
                    String stars = ConsoleUI.YELLOW + "★".repeat(score) + ConsoleUI.MUTED + "☆".repeat(5 - score)
                            + ConsoleUI.RESET + " " + ConsoleUI.BOLD + score + "/5" + ConsoleUI.RESET;
                    String reviewer = "  " + stars + ConsoleUI.MUTED + "   │   " + ConsoleUI.RESET
                            + ConsoleUI.CYAN + ConsoleUI.BOLD + r.getUsername() + ConsoleUI.RESET;
                    String dateText = (r.getCreatedAt() != null ? r.getCreatedAt().format(fmt) : "") + "  ";

                    System.out.println(ConsoleUI.MUTED + "┌" + "─".repeat(inner) + "┐" + ConsoleUI.RESET);
                    System.out.println(ConsoleUI.MUTED + "│" + ConsoleUI.RESET
                            + ConsoleUI.splitRow(reviewer, ConsoleUI.MUTED + dateText + ConsoleUI.RESET, inner)
                            + ConsoleUI.MUTED + "│" + ConsoleUI.RESET);

                    String comment = r.getComment();
                    if (comment != null && !comment.isBlank()) {
                        System.out.println(ConsoleUI.MUTED + "├" + "─".repeat(inner) + "┤" + ConsoleUI.RESET);
                        for (String line : wrapText(comment.trim(), inner - 4)) {
                            System.out.println(ConsoleUI.MUTED + "│" + ConsoleUI.RESET
                                    + ConsoleUI.fit("  " + line, inner)
                                    + ConsoleUI.MUTED + "│" + ConsoleUI.RESET);
                        }
                    }
                    System.out.println(ConsoleUI.MUTED + "└" + "─".repeat(inner) + "┘" + ConsoleUI.RESET);
                }
            }
            InputHandler.waitForEnter("Press [Enter] to return to Product Catalogue...");
        } catch (SQLException e) {
            ConsoleUI.error("Could not load product reviews: " + e.getMessage());
            InputHandler.waitForEnter();
        }
    }

    private static List<String> wrapText(String text, int maxWidth) {
        List<String> lines = new ArrayList<>();
        if (text == null || text.isEmpty() || maxWidth <= 0) {
            return lines;
        }
        String[] words = text.split("\\s+");
        StringBuilder current = new StringBuilder();
        for (String word : words) {
            while (word.length() > maxWidth) {
                if (current.length() > 0) {
                    lines.add(current.toString());
                    current.setLength(0);
                }
                lines.add(word.substring(0, maxWidth));
                word = word.substring(maxWidth);
            }
            if (current.length() == 0) {
                current.append(word);
            } else if (current.length() + 1 + word.length() <= maxWidth) {
                current.append(' ').append(word);
            } else {
                lines.add(current.toString());
                current.setLength(0);
                current.append(word);
            }
        }
        if (current.length() > 0) {
            lines.add(current.toString());
        }
        return lines;
    }
}
