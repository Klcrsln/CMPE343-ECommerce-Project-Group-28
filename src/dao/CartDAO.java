package dao;

import model.CartItem;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class CartDAO {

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
    public boolean removeItem(Connection conn, int userId, int productId) throws SQLException {
        String sql = "DELETE FROM cart_items WHERE user_id = ? AND product_id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.setInt(2, productId);
            return stmt.executeUpdate() > 0;
        }
    }

    
public boolean clearCart(Connection conn, int userId) throws SQLException {
    String sql = "DELETE FROM cart_items WHERE user_id = ?";

    try (PreparedStatement stmt = conn.prepareStatement(sql)) {
        stmt.setInt(1, userId);
        return stmt.executeUpdate() > 0;
    }
}

}
