
package dao;

import model.Order;
import model.OrderItem;

import java.sql.*;
import java.util.List;

public class OrderDAO {

    public int insertOrder(Connection conn, Order order) throws SQLException {

        String sql =
                "INSERT INTO orders " +
                "(user_id, user_coupon_id, subtotal, vat_total, shipping_fee, " +
                "coupon_discount, grand_total, delivery_address, payment_method, status) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement stmt =
                     conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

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
            stmt.setString(8, order.getDeliveryAddress());
            stmt.setString(9, order.getPaymentMethod());
            stmt.setString(10, order.getStatus());

            int affected = stmt.executeUpdate();

            if (affected != 1) {
                throw new SQLException("Creating order failed.");
            }

            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }

                throw new SQLException("Creating order failed, no ID obtained.");
            }
        }
    }

    public void insertOrderItems(
            Connection conn,
            int orderId,
            List<OrderItem> items
    ) throws SQLException {

        String sql =
                "INSERT INTO order_items " +
                "(order_id, product_id, product_name, quantity, " +
                "unit_price, vat_rate, line_total) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement stmt = conn.prepareStatement(sql)) {

            for (OrderItem item : items) {
                stmt.setInt(1, orderId);
                stmt.setInt(2, item.getProductId());
                stmt.setString(3, item.getProductNameSnapshot());
                stmt.setInt(4, item.getQuantity());
                stmt.setBigDecimal(5, item.getUnitPriceSnapshot());
                stmt.setBigDecimal(6, item.getVatRateSnapshot());
                stmt.setBigDecimal(7, item.getLineTotal());

                stmt.addBatch();
            }

            stmt.executeBatch();
        }
    }

    public boolean decrementStock(
            Connection conn,
            int productId,
            int quantity
    ) throws SQLException {

        String sql =
                "UPDATE products " +
                "SET stock = stock - ? " +
                "WHERE product_id = ? " +
                "AND is_active = TRUE " +
                "AND stock >= ?";

        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, quantity);
            stmt.setInt(2, productId);
            stmt.setInt(3, quantity);

            return stmt.executeUpdate() == 1;
        }
    }
}
