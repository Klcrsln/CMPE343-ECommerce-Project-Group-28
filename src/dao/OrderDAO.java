
package dao;

import model.Order;
import model.OrderItem;

import java.sql.*;
import java.util.List;

/**
 * Database access for creating orders, inserting order line items and decrementing product stock.
 */
public class OrderDAO {

    /**
     * Returns how many orders the user has completed. Use inside a transaction after locking the user.
     *
     * @param conn open connection
     * @param userId the user
     * @return number of completed orders
     * @throws SQLException on database failure
     */
    public int countOrders(Connection conn, int userId) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement("SELECT COUNT(*) FROM orders WHERE user_id = ?")) {
            stmt.setInt(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    /**
     * Locks the user's row so two checkouts of the same user run one after another.
     *
     * @param conn open connection inside a transaction
     * @param userId the user
     * @throws SQLException on database failure
     */
    public void lockUser(Connection conn, int userId) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement("SELECT user_id FROM users WHERE user_id = ? FOR UPDATE")) {
            stmt.setInt(1, userId);
            stmt.executeQuery().close();
        }
    }

    /**
     * Inserts an order row and returns its generated ID.
     *
     * @param conn open connection inside a transaction
     * @param order order to save
     * @return generated order ID
     * @throws SQLException on database failure
     */
    public int insertOrder(Connection conn, Order order) throws SQLException {

        String sql =
                "INSERT INTO orders " +
                "(user_id, user_coupon_id, subtotal, vat_total, shipping_fee, " +
                "coupon_discount, first_order_discount, grand_total, delivery_address, payment_method, status) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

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
            stmt.setBigDecimal(7, order.getFirstOrderDiscount());
            stmt.setBigDecimal(8, order.getTotalAmount());
            stmt.setString(9, order.getDeliveryAddress());
            stmt.setString(10, order.getPaymentMethod());
            stmt.setString(11, order.getStatus());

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

    /**
     * Inserts all line items belonging to a newly created order using a JDBC batch.
     *
     * @param conn open connection inside a transaction
     * @param orderId parent order ID
     * @param items line items to persist
     * @throws SQLException on database failure
     */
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

    /**
     * Atomically decrements a product's stock if the product is active and has sufficient inventory.
     *
     * @param conn open connection inside a transaction
     * @param productId product ID
     * @param quantity units to deduct
     * @return true if the stock was successfully decremented
     * @throws SQLException on database failure
     */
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
