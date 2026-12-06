package service;

import dao.ProductDAO;
import model.Product;
import model.Rating;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Validation and business rules for browsing, managing and rating products.
 */
public class ProductService {

    private static final BigDecimal MAX_PRICE = new BigDecimal("99999999.99");
    private final ProductDAO dao = new ProductDAO();

    /**
     * Returns the available categories.
     *
     * @return category ID to name map
     * @throws SQLException on database failure
     */
    public Map<Integer, String> categories() throws SQLException {
        return dao.listCategories();
    }

    /**
     * Searches the active catalogue.
     *
     * @param term name text (may be empty)
     * @param sortField name, price, rating or stock
     * @param ascending sort direction
     * @param categoryId category filter or null
     * @return matching products
     * @throws SQLException on database failure
     */
    public List<Product> browse(String term, String sortField, boolean ascending, Integer categoryId)
            throws SQLException {
        return dao.search(term, sortField, ascending, categoryId, null, false);
    }

    /**
     * Lists every product including deleted ones (admin view).
     *
     * @return all products
     * @throws SQLException on database failure
     */
    public List<Product> listAll() throws SQLException {
        return dao.search("", "name", true, null, null, true);
    }

    /**
     * Lists a seller's own active products.
     *
     * @param sellerId the seller
     * @return products
     * @throws SQLException on database failure
     */
    public List<Product> listOwn(int sellerId) throws SQLException {
        return dao.search("", "name", true, null, sellerId, false);
    }

    /**
     * Finds a single active product by ID, or returns {@code null} if unavailable.
     *
     * @param productId product ID
     * @return active product or {@code null}
     * @throws SQLException on database failure
     */
    public Product findActiveById(int productId) throws SQLException {
        if (productId <= 0) {
            return null;
        }
        return dao.findActiveById(productId);
    }

    /**
     * Adds a product after validating every field.
     *
     * @param sellerId seller's user ID
     * @param categoryId category ID
     * @param name product name
     * @param price unit price excluding VAT
     * @param condition NEW or SECONDHAND
     * @param vat VAT percentage (0 to 100)
     * @param stock initial stock quantity
     * @return new product ID
     * @throws IllegalArgumentException with a user-friendly message for invalid data
     * @throws SQLException on database failure
     */
    public int add(int sellerId, int categoryId, String name, double price, String condition,
                   double vat, int stock) throws SQLException {
        validate(name, price, condition, vat, stock);
        return dao.insert(sellerId, categoryId, name.trim(), money(price), condition.toUpperCase(Locale.ROOT),
                money(vat), stock);
    }

    /**
     * Updates the seller's own product after validating every field.
     *
     * @param sellerId seller's user ID
     * @param productId product ID to update
     * @param categoryId updated category ID
     * @param name updated product name
     * @param price updated unit price excluding VAT
     * @param condition updated condition (NEW or SECONDHAND)
     * @param vat updated VAT percentage
     * @param stock updated stock quantity
     * @return true if updated
     * @throws IllegalArgumentException with a user-friendly message for invalid data
     * @throws SQLException on database failure
     */
    public boolean update(int sellerId, int productId, int categoryId, String name, double price,
                          String condition, double vat, int stock) throws SQLException {
        validate(name, price, condition, vat, stock);
        return dao.update(sellerId, productId, categoryId, name.trim(), money(price),
                condition.toUpperCase(Locale.ROOT), money(vat), stock);
    }

    /**
     * Deletes the seller's own product.
     *
     * @param sellerId seller's user ID
     * @param productId product ID to delete
     * @return true if deleted
     * @throws SQLException on database failure
     */
    public boolean delete(int sellerId, int productId) throws SQLException {
        return dao.delete(sellerId, productId);
    }

    /**
     * Checks whether the user has purchased the specified product and is eligible to rate it.
     *
     * @param userId buyer's user ID
     * @param productId product ID to check
     * @return true if the user has purchased the product
     * @throws SQLException on database failure
     */
    public boolean hasPurchased(int userId, int productId) throws SQLException {
        if (productId <= 0) {
            return false;
        }
        return dao.hasPurchased(userId, productId);
    }

    /**
     * Rates a purchased product with a score from 1 to 5.
     *
     * @param userId buyer's user ID
     * @param productId purchased product ID
     * @param score rating score from 1 to 5
     * @param comment optional review comment
     * @return false if the customer never bought the product
     * @throws IllegalArgumentException if the score or comment is invalid
     * @throws SQLException on database failure
     */
    public boolean rate(int userId, int productId, int score, String comment) throws SQLException {
        if (score < 1 || score > 5) {
            throw new IllegalArgumentException("Rating must be between 1 and 5.");
        }
        if (comment != null && comment.length() > 500) {
            throw new IllegalArgumentException("Comment can be at most 500 characters.");
        }
        return dao.saveRating(userId, productId, score, comment == null || comment.isBlank() ? null : comment.trim());
    }

    /**
     * Lists distinct active products that a buyer has purchased and can rate.
     *
     * @param userId buyer's user ID
     * @return rows of {@code [product_id, name, category_name, existing_score_or_null]}
     * @throws SQLException on database failure
     */
    public List<String[]> getPurchasedRateableProducts(int userId) throws SQLException {
        if (userId <= 0) {
            return Collections.emptyList();
        }
        return dao.findPurchasedRateableProducts(userId);
    }

    /**
     * Lists all customer ratings and written reviews for a product.
     *
     * @param productId target product ID
     * @return list of reviews (newest first)
     * @throws SQLException on database failure
     */
    public List<Rating> getReviews(int productId) throws SQLException {
        if (productId <= 0) {
            return Collections.emptyList();
        }
        return dao.findRatingsByProduct(productId);
    }

    private BigDecimal money(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP);
    }

    private void validate(String name, double price, String condition, double vat, int stock) {
        if (name == null || name.trim().isEmpty() || name.trim().length() > 150) {
            throw new IllegalArgumentException("Name is required and must be at most 150 characters.");
        }
        if (Double.isNaN(price) || Double.isInfinite(price) || price <= 0
                || money(price).compareTo(new BigDecimal("0.01")) < 0) {
            throw new IllegalArgumentException("Price must be at least 0.01 TL.");
        }
        if (money(price).compareTo(MAX_PRICE) > 0) {
            throw new IllegalArgumentException("Price is too large.");
        }
        if (!"NEW".equalsIgnoreCase(condition) && !"SECONDHAND".equalsIgnoreCase(condition)) {
            throw new IllegalArgumentException("Condition must be NEW or SECONDHAND.");
        }
        if (Double.isNaN(vat) || Double.isInfinite(vat) || vat < 0 || vat > 100) {
            throw new IllegalArgumentException("VAT rate must be between 0 and 100.");
        }
        if (stock < 0) {
            throw new IllegalArgumentException("Stock cannot be negative.");
        }
    }
}
