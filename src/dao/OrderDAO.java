package dao;

import model.Order;
import model.OrderItem;

import java.sql.*;
import java.util.List;

public class OrderDAO {

    public int insertOrder(Connection conn, Order order) throws SQLException {
        String sql = "INSERT INTO orders (user_id, user_coupon_id, subtotal, vat_total, " +
                     "shipping_fee, coupon_discount, grand_total, wheel_spun) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, FALSE)";

        try (PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setInt(1, order.getUserId());
            if (order.getUserCouponId() != null) {
                stmt.setInt(2, order.getUserCouponId());
            } else {
                stmt.setNull(2, Types.INTEGER);
            }
            stmt.setBigDecimal(3, order.getSubtotalAmount());
            stmt.setBigDecimal(4, order.getVatAmount());
            stmt.setBigDecimal(5, order.getShippingFee());
            stmt.setBigDecimal(6, order.getDiscountAmount());
            stmt.setBigDecimal(7, order.getTotalAmount());

            int affected = stmt.executeUpdate();
            if (affected == 0) {
                throw new SQLException("Creating order failed, no rows affected.");
            }

            try (ResultSet generatedKeys = stmt.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    return generatedKeys.getInt(1);
                } else {
                    throw new SQLException("Creating order failed, no ID obtained.");
                }
            }
        }
    }

    public void insertOrderItems(Connection conn, int orderId, List<OrderItem> items) throws SQLException {
        String sql = "INSERT INTO order_items (order_id, product_id, product_name, quantity, " +
                     "unit_price, vat_rate) VALUES (?, ?, ?, ?, ?, ?)";

        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            for (OrderItem item : items) {
                stmt.setInt(1, orderId);
                stmt.setInt(2, item.getProductId());
                stmt.setString(3, item.getProductNameSnapshot());
                stmt.setInt(4, item.getQuantity());
                stmt.setBigDecimal(5, item.getUnitPriceSnapshot());
                stmt.setBigDecimal(6, item.getVatRateSnapshot());
                stmt.addBatch();
            }
            stmt.executeBatch();
        }
    }

    public boolean decrementStock(Connection conn, int productId, int quantity) throws SQLException {
        String sql = "UPDATE products SET stock = stock - ? WHERE product_id = ? AND stock >= ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, quantity);
            stmt.setInt(2, productId);
            stmt.setInt(3, quantity);
            return stmt.executeUpdate() > 0;
        }
    }
}
