package dao;

import model.CartItem;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Database access object for shopping cart rows in {@code cart_items}.
 */
public class CartDAO {

    /**
     * Loads all shopping cart items for a user along with live product details.
     *
     * @param conn open database connection
     * @param userId cart owner's user ID
     * @return ordered list of cart items
     * @throws SQLException on database failure
     */
    public List<CartItem> getCartItemsByUserId(Connection conn, int userId) throws SQLException {
        List<CartItem> items = new ArrayList<>();
        String sql = "SELECT c.user_id, c.product_id, c.quantity, " +
                     "p.name, p.price, p.vat_rate, p.stock, (p.is_active = 1 AND u.role = 'SELLER') AS is_active " +
                     "FROM cart_items c " +
                     "JOIN products p ON c.product_id = p.product_id " +
                     "JOIN users u ON p.seller_id = u.user_id " +
                     "WHERE c.user_id = ? " +
                     "ORDER BY c.product_id ASC";

        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    CartItem item = new CartItem(
                        rs.getInt("user_id"),
                        rs.getInt("product_id"),
                        rs.getInt("quantity")
                    );
                    item.setProductName(rs.getString("name"));
                    item.setUnitPrice(rs.getBigDecimal("price"));
                    item.setVatRate(rs.getBigDecimal("vat_rate"));
                    item.setAvailableStock(rs.getInt("stock"));
                    item.setActive(rs.getBoolean("is_active"));
                    items.add(item);
                }
            }
        }
        return items;
    }

    /**
     * Locks and returns all cart rows for a user inside an active checkout transaction.
     *
     * @param conn open transactional connection
     * @param userId cart owner's user ID
     * @return locked cart items ordered by product ID
     * @throws SQLException on database failure
     */
    public List<CartItem> lockAndGetCartItemsByUserId(Connection conn, int userId) throws SQLException {
        List<CartItem> items = new ArrayList<>();
        String sql = "SELECT user_id, product_id, quantity FROM cart_items " +
                     "WHERE user_id = ? ORDER BY product_id ASC FOR UPDATE";

        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    items.add(new CartItem(
                        rs.getInt("user_id"),
                        rs.getInt("product_id"),
                        rs.getInt("quantity")
                    ));
                }
            }
        }
        return items;
    }

    /**
     * Checks whether a product is already present in the user's cart.
     *
     * @param conn open database connection
     * @param userId cart owner's user ID
     * @param productId target product ID
     * @return true if the item exists in the cart
     * @throws SQLException on database failure
     */
    public boolean itemExists(Connection conn, int userId, int productId) throws SQLException {
        String sql = "SELECT 1 FROM cart_items WHERE user_id = ? AND product_id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.setInt(2, productId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    /**
     * Inserts a product into the cart or increments its quantity when already present.
     *
     * @param conn open database connection
     * @param userId cart owner's user ID
     * @param productId target product ID
     * @param quantityToAdd positive quantity to add
     * @return true if the cart was modified
     * @throws SQLException on database failure
     */
    public boolean addOrUpdateItem(Connection conn, int userId, int productId, int quantityToAdd) throws SQLException {
        String sql = "INSERT INTO cart_items (user_id, product_id, quantity) VALUES (?, ?, ?) " +
                     "ON DUPLICATE KEY UPDATE quantity = quantity + ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.setInt(2, productId);
            stmt.setInt(3, quantityToAdd);
            stmt.setInt(4, quantityToAdd);
            return stmt.executeUpdate() > 0;
        }
    }
    /**
     * Updates the quantity of an existing cart item.
     *
     * @param conn open database connection
     * @param userId cart owner's user ID
     * @param productId target product ID
     * @param newQuantity new positive quantity
     * @return true if the stored quantity matches {@code newQuantity}
     * @throws SQLException on database failure
     */
    public boolean updateQuantity(Connection conn, int userId, int productId, int newQuantity)
        throws SQLException {

    String sql = "UPDATE cart_items SET quantity = ? " +
                 "WHERE user_id = ? AND product_id = ?";

    try (PreparedStatement stmt = conn.prepareStatement(sql)) {
        stmt.setInt(1, newQuantity);
        stmt.setInt(2, userId);
        stmt.setInt(3, productId);

        stmt.executeUpdate();
    }

    String checkSql = "SELECT quantity FROM cart_items " +
                      "WHERE user_id = ? AND product_id = ?";

    try (PreparedStatement stmt = conn.prepareStatement(checkSql)) {
        stmt.setInt(1, userId);
        stmt.setInt(2, productId);

        try (ResultSet rs = stmt.executeQuery()) {
            return rs.next() && rs.getInt("quantity") == newQuantity;
        }
    }
}
    /**
     * Removes a single product from the user's cart.
     *
     * @param conn open database connection
     * @param userId cart owner's user ID
     * @param productId target product ID
     * @return true if a row was removed
     * @throws SQLException on database failure
     */
    public boolean removeItem(Connection conn, int userId, int productId) throws SQLException {
        String sql = "DELETE FROM cart_items WHERE user_id = ? AND product_id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.setInt(2, productId);
            return stmt.executeUpdate() > 0;
        }
    }

    
    /**
     * Deletes all items from the user's cart.
     *
     * @param conn open database connection
     * @param userId cart owner's user ID
     * @return true if at least one row was deleted
     * @throws SQLException on database failure
     */
    public boolean clearCart(Connection conn, int userId) throws SQLException {
    String sql = "DELETE FROM cart_items WHERE user_id = ?";

    try (PreparedStatement stmt = conn.prepareStatement(sql)) {
        stmt.setInt(1, userId);
        return stmt.executeUpdate() > 0;
    }
}

}
