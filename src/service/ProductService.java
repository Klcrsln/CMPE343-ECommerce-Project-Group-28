package service;

import dao.ProductDAO;
import model.Product;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.util.List;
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
     * Adds a product after validating every field.
     *
     * @return new product ID
     * @throws IllegalArgumentException with a user-friendly message for invalid data
     * @throws SQLException on database failure
     */
    public int add(int sellerId, int categoryId, String name, double price, String condition,
                   double vat, int stock) throws SQLException {
        validate(name, price, condition, vat, stock);
        return dao.insert(sellerId, categoryId, name.trim(), money(price), condition.toUpperCase(),
                money(vat), stock);
    }

    /**
     * Updates the seller's own product after validating every field.
     *
     * @return true if updated
     * @throws IllegalArgumentException with a user-friendly message for invalid data
     * @throws SQLException on database failure
     */
    public boolean update(int sellerId, int productId, int categoryId, String name, double price,
                          String condition, double vat, int stock) throws SQLException {
        validate(name, price, condition, vat, stock);
        return dao.update(sellerId, productId, categoryId, name.trim(), money(price),
                condition.toUpperCase(), money(vat), stock);
    }

    /**
     * Deletes the seller's own product.
     *
     * @return true if deleted
     * @throws SQLException on database failure
     */
    public boolean delete(int sellerId, int productId) throws SQLException {
        return dao.delete(sellerId, productId);
    }

    /**
     * Rates a purchased product with a score from 1 to 5.
     *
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
        return dao.saveRating(userId, productId, score, comment == null || comment.isEmpty() ? null : comment);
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
