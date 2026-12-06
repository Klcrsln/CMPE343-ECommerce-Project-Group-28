package dao;

import database.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Read-only queries for purchase history, sales history, user lists and
 * statistics.
 * Rows are returned as string arrays ready for display.
 */
public class ReportDAO {

    /**
     * Lists every purchased line of a customer, newest order first.
     * Columns: order_id, date, product, quantity, unit price, line total, order
     * grand total.
     *
     * @param userId the customer
     * @return rows
     * @throws SQLException on database failure
     */
    public List<String[]> purchaseHistory(int userId) throws SQLException {
        String sql = "SELECT o.order_id, o.created_at, oi.product_name, oi.quantity, oi.unit_price, "
                + "oi.line_total, o.grand_total, oi.product_id FROM orders o JOIN order_items oi ON oi.order_id = o.order_id "
                + "WHERE o.user_id = ? ORDER BY o.order_id DESC, oi.order_item_id";
        return query(sql, userId, 8);
    }

    /**
     * Lists sales of a seller's own products.
     * Columns: order_id, date, buyer username, product, quantity, line total.
     *
     * @param sellerId the seller
     * @return rows
     * @throws SQLException on database failure
     */
    public List<String[]> sellerSales(int sellerId) throws SQLException {
        String sql = "SELECT o.order_id, o.created_at, u.username, oi.product_name, oi.quantity, oi.line_total "
                + "FROM order_items oi JOIN orders o ON o.order_id = oi.order_id "
                + "JOIN products p ON p.product_id = oi.product_id JOIN users u ON u.user_id = o.user_id "
                + "WHERE p.seller_id = ? ORDER BY o.order_id DESC, oi.order_item_id";
        return query(sql, sellerId, 6);
    }

    /**
     * Lists all users. Columns: id, username, full name, email, role, seller
     * status, created.
     *
     * @return rows
     * @throws SQLException on database failure
     */
    public List<String[]> listUsers() throws SQLException {
        String sql = "SELECT user_id, username, CONCAT(name, ' ', surname), email, role, seller_status, created_at "
                + "FROM users ORDER BY user_id";
        return query(sql, null, 7);
    }

    /**
     * Builds statistics about one seller's activity.
     *
     * @param sellerId the seller
     * @return label to value map
     * @throws SQLException on database failure
     */
    public Map<String, String> sellerStatistics(int sellerId) throws SQLException {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("Active products",
                scalar("SELECT COUNT(*) FROM products WHERE seller_id = ? AND is_active = TRUE", sellerId));
        m.put("Products low on stock (<5)", scalar(
                "SELECT COUNT(*) FROM products WHERE seller_id = ? AND is_active = TRUE AND stock < 5", sellerId));
        m.put("Orders containing my products", scalar(
                "SELECT COUNT(DISTINCT oi.order_id) FROM order_items oi JOIN products p ON p.product_id = oi.product_id WHERE p.seller_id = ?",
                sellerId));
        m.put("Units sold", scalar(
                "SELECT COALESCE(SUM(oi.quantity),0) FROM order_items oi JOIN products p ON p.product_id = oi.product_id WHERE p.seller_id = ?",
                sellerId));
        m.put("Revenue incl. VAT (TL)", scalar(
                "SELECT COALESCE(SUM(oi.line_total),0) FROM order_items oi JOIN products p ON p.product_id = oi.product_id WHERE p.seller_id = ?",
                sellerId));
        m.put("Average product rating", scalar(
                "SELECT COALESCE(ROUND(AVG(rating_avg),2),0) FROM products WHERE seller_id = ? AND is_active = TRUE AND rating_count > 0",
                sellerId));
        m.put("Best seller", scalar(
                "SELECT COALESCE((SELECT CONCAT(oi.product_name, ' (', SUM(oi.quantity), ' units)') FROM order_items oi JOIN products p ON p.product_id = oi.product_id WHERE p.seller_id = ? GROUP BY oi.product_id, oi.product_name ORDER BY SUM(oi.quantity) DESC LIMIT 1), '-')",
                sellerId));
        return m;
    }

    /**
     * Builds system-wide statistics.
     *
     * @return label to value map
     * @throws SQLException on database failure
     */
    public Map<String, String> systemStatistics() throws SQLException {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("Customers", scalar("SELECT COUNT(*) FROM users WHERE role = 'CUSTOMER'", null));
        m.put("Sellers", scalar("SELECT COUNT(*) FROM users WHERE role = 'SELLER'", null));
        m.put("Admins", scalar("SELECT COUNT(*) FROM users WHERE role = 'ADMIN'", null));
        m.put("Pending seller applications",
                scalar("SELECT COUNT(*) FROM users WHERE seller_status = 'PENDING'", null));
        m.put("Active products", scalar(
                "SELECT COUNT(*) FROM products p JOIN users u ON u.user_id = p.seller_id WHERE p.is_active = TRUE AND u.role = 'SELLER'", null));
        m.put("Total stock units", scalar(
                "SELECT COALESCE(SUM(p.stock),0) FROM products p JOIN users u ON u.user_id = p.seller_id WHERE p.is_active = TRUE AND u.role = 'SELLER'", null));
        m.put("Completed orders", scalar("SELECT COUNT(*) FROM orders", null));
        m.put("Units sold", scalar("SELECT COALESCE(SUM(quantity),0) FROM order_items", null));
        m.put("Total revenue (TL)", scalar("SELECT COALESCE(SUM(grand_total),0) FROM orders", null));
        m.put("Coupons won / used",
                scalar("SELECT CONCAT(COUNT(*), ' / ', COALESCE(SUM(is_used),0)) FROM user_coupons", null));
        m.put("Ratings submitted", scalar("SELECT COUNT(*) FROM ratings", null));
        m.put("Top product", scalar(
                "SELECT COALESCE((SELECT CONCAT(product_name, ' (', SUM(quantity), ' units)') FROM order_items GROUP BY product_id, product_name ORDER BY SUM(quantity) DESC LIMIT 1), '-')",
                null));
        return m;
    }

    private String scalar(String sql, Integer param) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection();
                PreparedStatement s = c.prepareStatement(sql)) {
            if (param != null) {
                s.setInt(1, param);
            }
            try (ResultSet r = s.executeQuery()) {
                return r.next() ? r.getString(1) : "0";
            }
        }
    }

    private List<String[]> query(String sql, Integer param, int columns) throws SQLException {
        List<String[]> rows = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection();
                PreparedStatement s = c.prepareStatement(sql)) {
            if (param != null) {
                s.setInt(1, param);
            }
            try (ResultSet r = s.executeQuery()) {
                while (r.next()) {
                    String[] row = new String[columns];
                    for (int i = 0; i < columns; i++) {
                        row[i] = r.getString(i + 1);
                    }
                    rows.add(row);
                }
            }
        }
        return rows;
    }
}
