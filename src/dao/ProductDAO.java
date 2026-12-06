package dao;

import database.DatabaseConnection;
import model.Product;
import model.Rating;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Database access for products, categories and ratings. All queries are parameterized.
 */
public class ProductDAO {

    private static final String APPROVED_OWNER_JOIN =
            "JOIN users u ON u.user_id = p.seller_id AND u.role = 'SELLER' AND u.seller_status = 'APPROVED' ";

    private static final String SELECT = "SELECT p.product_id, p.seller_id, CONCAT(u.name, ' ', u.surname) AS seller_name, "
            + "p.category_id, c.category_name, p.name, p.price, p.product_condition, p.rating_avg, p.rating_count, "
            + "p.vat_rate, p.stock, p.is_active FROM products p "
            + "JOIN categories c ON c.category_id = p.category_id JOIN users u ON u.user_id = p.seller_id ";

    /**
     * Lists all categories.
     *
     * @return map of category ID to name
     * @throws SQLException on database failure
     */
    public Map<Integer, String> listCategories() throws SQLException {
        Map<Integer, String> result = new LinkedHashMap<>();
        try (Connection c = DatabaseConnection.getConnection();
             Statement s = c.createStatement();
             ResultSet r = s.executeQuery("SELECT category_id, category_name FROM categories ORDER BY category_id")) {
            while (r.next()) {
                result.put(r.getInt(1), r.getString(2));
            }
        }
        return result;
    }

    /**
     * Searches products by name and sorts them. The sort field is chosen from a fixed whitelist.
     *
     * @param term text the name must contain (may be empty)
     * @param sortField one of name, price, rating, stock
     * @param ascending true for ascending order
     * @param categoryId category filter or null
     * @param sellerId seller filter or null
     * @param includeInactive true to include deleted products
     * @return matching products
     * @throws SQLException on database failure
     */
    public List<Product> search(String term, String sortField, boolean ascending, Integer categoryId,
                                Integer sellerId, boolean includeInactive) throws SQLException {
        String column;
        switch (sortField) {
            case "price": column = "p.price"; break;
            case "rating": column = "p.rating_avg"; break;
            case "stock": column = "p.stock"; break;
            default: column = "p.name";
        }
        StringBuilder sql = new StringBuilder(SELECT).append("WHERE p.name LIKE ? ESCAPE '\\\\' ");
        if (!includeInactive) {
            sql.append("AND p.is_active = TRUE AND u.role = 'SELLER' ");
        }
        if (categoryId != null) {
            sql.append("AND p.category_id = ? ");
        }
        if (sellerId != null) {
            sql.append("AND p.seller_id = ? ");
        }
        sql.append("ORDER BY ").append(column).append(ascending ? " ASC" : " DESC").append(", p.product_id");

        String escaped = term.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        List<Product> products = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement s = c.prepareStatement(sql.toString())) {
            int i = 1;
            s.setString(i++, "%" + escaped + "%");
            if (categoryId != null) {
                s.setInt(i++, categoryId);
            }
            if (sellerId != null) {
                s.setInt(i, sellerId);
            }
            try (ResultSet r = s.executeQuery()) {
                while (r.next()) {
                    products.add(map(r));
                }
            }
        }
        return products;
    }

    private Product map(ResultSet r) throws SQLException {
        return new Product(r.getInt("product_id"), r.getInt("seller_id"), r.getString("seller_name"),
                r.getInt("category_id"), r.getString("category_name"), r.getString("name"),
                r.getBigDecimal("price"), r.getString("product_condition"), r.getBigDecimal("rating_avg"),
                r.getInt("rating_count"), r.getBigDecimal("vat_rate"), r.getInt("stock"), r.getBoolean("is_active"));
    }

    /**
     * Finds a single active storefront product by its ID.
     *
     * @param productId product ID
     * @return matching active product, or {@code null} if not found or inactive
     * @throws SQLException on database failure
     */
    public Product findActiveById(int productId) throws SQLException {
        String sql = SELECT + "WHERE p.product_id = ? AND p.is_active = TRUE "
                + "AND u.role = 'SELLER' AND u.seller_status = 'APPROVED'";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement s = c.prepareStatement(sql)) {
            s.setInt(1, productId);
            try (ResultSet r = s.executeQuery()) {
                return r.next() ? map(r) : null;
            }
        }
    }

    /**
     * Inserts a new product for a seller.
     *
     * @param sellerId seller's user ID
     * @param categoryId product category ID
     * @param name product name
     * @param price unit price excluding VAT
     * @param condition product condition (NEW or SECONDHAND)
     * @param vatRate VAT percentage (0 to 100)
     * @param stock initial stock quantity
     * @return generated product ID
     * @throws SQLException on database failure
     */
    public int insert(int sellerId, int categoryId, String name, BigDecimal price, String condition,
                      BigDecimal vatRate, int stock) throws SQLException {
        String sql = "INSERT INTO products (seller_id, category_id, name, price, product_condition, vat_rate, stock) "
                + "SELECT ?, ?, ?, ?, ?, ?, ? FROM users "
                + "WHERE user_id = ? AND role = 'SELLER' AND seller_status = 'APPROVED'";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement s = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            s.setInt(1, sellerId);
            s.setInt(2, categoryId);
            s.setString(3, name);
            s.setBigDecimal(4, price);
            s.setString(5, condition);
            s.setBigDecimal(6, vatRate);
            s.setInt(7, stock);
            s.setInt(8, sellerId);
            if (s.executeUpdate() != 1) {
                throw new SQLException("Only sellers may add products.");
            }
            try (ResultSet keys = s.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : 0;
            }
        }
    }

    /**
     * Updates a product owned by the given seller while their seller role is active.
     *
     * @param sellerId seller's user ID
     * @param productId product ID to update
     * @param categoryId updated category ID
     * @param name updated product name
     * @param price updated unit price excluding VAT
     * @param condition updated product condition
     * @param vatRate updated VAT percentage
     * @param stock updated stock quantity
     * @return true if a row was updated
     * @throws SQLException on database failure
     */
    public boolean update(int sellerId, int productId, int categoryId, String name, BigDecimal price,
                          String condition, BigDecimal vatRate, int stock) throws SQLException {
        String sql = "UPDATE products p " + APPROVED_OWNER_JOIN
                + "SET p.category_id = ?, p.name = ?, p.price = ?, p.product_condition = ?, "
                + "p.vat_rate = ?, p.stock = ? WHERE p.product_id = ? AND p.seller_id = ? AND p.is_active = TRUE";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement s = c.prepareStatement(sql)) {
            s.setInt(1, categoryId);
            s.setString(2, name);
            s.setBigDecimal(3, price);
            s.setString(4, condition);
            s.setBigDecimal(5, vatRate);
            s.setInt(6, stock);
            s.setInt(7, productId);
            s.setInt(8, sellerId);
            return s.executeUpdate() == 1;
        }
    }

    /**
     * Deletes a product from the catalogue (soft delete keeps order history intact),
     * while the owner still has seller privileges.
     *
     * @param sellerId seller's user ID
     * @param productId product ID to soft-delete
     * @return true if a product was deleted
     * @throws SQLException on database failure
     */
    public boolean delete(int sellerId, int productId) throws SQLException {
        String sql = "UPDATE products p " + APPROVED_OWNER_JOIN
                + "SET p.is_active = FALSE WHERE p.product_id = ? AND p.seller_id = ? AND p.is_active = TRUE";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement s = c.prepareStatement(sql)) {
            s.setInt(1, productId);
            s.setInt(2, sellerId);
            return s.executeUpdate() == 1;
        }
    }

    /**
     * Checks whether a customer has purchased a product.
     *
     * @param userId buyer's user ID
     * @param productId product ID
     * @return true if the user has purchased the product
     * @throws SQLException on database failure
     */
    public boolean hasPurchased(int userId, int productId) throws SQLException {
        String sql = "SELECT 1 FROM order_items oi JOIN orders o ON o.order_id = oi.order_id "
                + "WHERE o.user_id = ? AND oi.product_id = ? LIMIT 1";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement s = c.prepareStatement(sql)) {
            s.setInt(1, userId);
            s.setInt(2, productId);
            try (ResultSet r = s.executeQuery()) {
                return r.next();
            }
        }
    }

    /**
     * Saves (or replaces) a customer's rating and recalculates the product's average.
     * Fails if the customer never purchased the product.
     *
     * @param userId buyer's user ID
     * @param productId purchased product ID
     * @param score rating score from 1 to 5
     * @param comment optional review comment
     * @return true if the rating was saved
     * @throws SQLException on database failure
     */
    public boolean saveRating(int userId, int productId, int score, String comment) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                if (!lockActiveNotOwnProduct(c, userId, productId) || !hasPurchased(c, userId, productId)) {
                    c.rollback();
                    return false;
                }
                String upsert = "INSERT INTO ratings (user_id, product_id, score, comment) VALUES (?, ?, ?, ?) "
                        + "ON DUPLICATE KEY UPDATE score = VALUES(score), comment = VALUES(comment)";
                try (PreparedStatement s = c.prepareStatement(upsert)) {
                    s.setInt(1, userId);
                    s.setInt(2, productId);
                    s.setInt(3, score);
                    s.setString(4, comment);
                    s.executeUpdate();
                }
                String avg = "UPDATE products SET rating_avg = (SELECT ROUND(AVG(score), 2) FROM ratings WHERE product_id = ?), "
                        + "rating_count = (SELECT COUNT(*) FROM ratings WHERE product_id = ?) WHERE product_id = ?";
                try (PreparedStatement s = c.prepareStatement(avg)) {
                    s.setInt(1, productId);
                    s.setInt(2, productId);
                    s.setInt(3, productId);
                    s.executeUpdate();
                }
                c.commit();
                return true;
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

    /**
     * Lists all customer ratings and written reviews for a product, newest first.
     *
     * @param productId target product ID
     * @return ordered list of ratings for the product
     * @throws SQLException on database failure
     */
    public List<Rating> findRatingsByProduct(int productId) throws SQLException {
        String sql = "SELECT r.rating_id, r.user_id, r.product_id, r.score, r.comment, r.created_at, "
                + "CONCAT(u.name, ' ', u.surname) AS reviewer_name, p.name AS product_name "
                + "FROM ratings r "
                + "JOIN users u ON u.user_id = r.user_id "
                + "JOIN products p ON p.product_id = r.product_id "
                + "WHERE r.product_id = ? "
                + "ORDER BY r.created_at DESC, r.rating_id DESC";
        List<Rating> list = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement s = c.prepareStatement(sql)) {
            s.setInt(1, productId);
            try (ResultSet r = s.executeQuery()) {
                while (r.next()) {
                    Rating rating = new Rating(
                            r.getInt("user_id"),
                            r.getInt("product_id"),
                            r.getInt("score"),
                            r.getString("comment")
                    );
                    rating.setRatingId(r.getInt("rating_id"));
                    Timestamp ts = r.getTimestamp("created_at");
                    if (ts != null) {
                        rating.setCreatedAt(ts.toLocalDateTime());
                    }
                    rating.setUsername(r.getString("reviewer_name"));
                    rating.setProductName(r.getString("product_name"));
                    list.add(rating);
                }
            }
        }
        return list;
    }

    /**
     * Lists distinct active products that a buyer has purchased, along with any existing score by that buyer.
     *
     * @param userId buyer's user ID
     * @return rows of {@code [product_id, name, category_name, existing_score_or_null]}
     * @throws SQLException on database failure
     */
    public List<String[]> findPurchasedRateableProducts(int userId) throws SQLException {
        String sql = "SELECT DISTINCT p.product_id, p.name, c.category_name, r.score "
                + "FROM order_items oi "
                + "JOIN orders o ON o.order_id = oi.order_id "
                + "JOIN products p ON p.product_id = oi.product_id "
                + APPROVED_OWNER_JOIN
                + "JOIN categories c ON c.category_id = p.category_id "
                + "LEFT JOIN ratings r ON r.product_id = p.product_id AND r.user_id = o.user_id "
                + "WHERE o.user_id = ? AND p.is_active = TRUE AND p.seller_id <> ? "
                + "ORDER BY p.product_id";
        List<String[]> rows = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement s = conn.prepareStatement(sql)) {
            s.setInt(1, userId);
            s.setInt(2, userId);
            try (ResultSet rs = s.executeQuery()) {
                while (rs.next()) {
                    rows.add(new String[]{
                            rs.getString("product_id"),
                            rs.getString("name"),
                            rs.getString("category_name"),
                            rs.getString("score")
                    });
                }
            }
        }
        return rows;
    }

    private boolean lockActiveNotOwnProduct(Connection c, int userId, int productId) throws SQLException {
        String sql = "SELECT p.seller_id, p.is_active FROM products p "
                + APPROVED_OWNER_JOIN
                + "WHERE p.product_id = ? FOR UPDATE";
        try (PreparedStatement s = c.prepareStatement(sql)) {
            s.setInt(1, productId);
            try (ResultSet r = s.executeQuery()) {
                return r.next() && r.getBoolean("is_active") && r.getInt("seller_id") != userId;
            }
        }
    }

    private boolean hasPurchased(Connection c, int userId, int productId) throws SQLException {
        String sql = "SELECT 1 FROM order_items oi JOIN orders o ON o.order_id = oi.order_id "
                + "WHERE o.user_id = ? AND oi.product_id = ? LIMIT 1";
        try (PreparedStatement s = c.prepareStatement(sql)) {
            s.setInt(1, userId);
            s.setInt(2, productId);
            try (ResultSet r = s.executeQuery()) {
                return r.next();
            }
        }
    }
}
