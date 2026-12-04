package service;

import dao.CartDAO;
import dao.CouponDAO;
import dao.OrderDAO;
import database.DatabaseConnection;
import model.CartItem;
import model.Order;
import model.OrderItem;
import model.UserCoupon;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class CheckoutService {
    private final CartDAO cartDAO = new CartDAO();
    private final OrderDAO orderDAO = new OrderDAO();
    private final CouponDAO couponDAO = new CouponDAO();
    private final CartService cartService = new CartService();
    private final CouponService couponService = new CouponService();

    public Order processCheckout(
            int userId,
            Integer userCouponId,
            String deliveryAddress,
            BigDecimal expectedGrandTotal
    ) throws Exception {
        if (deliveryAddress == null || deliveryAddress.trim().isEmpty()) {
            throw new IllegalArgumentException("Delivery address cannot be empty.");
        }
        if (expectedGrandTotal == null || expectedGrandTotal.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Expected order total is invalid.");
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                // Patronun kuralı: cart_items kayıtları da SELECT ... FOR UPDATE ile kilitlenir
                List<CartItem> lockedCartItems = cartDAO.lockAndGetCartItemsByUserId(conn, userId);
                if (lockedCartItems.isEmpty()) {
                    throw new IllegalStateException("Cannot checkout with an empty cart.");
                }

                // Deadlock önlemek için product_id artan sırasıyla sıralama
                lockedCartItems.sort(Comparator.comparingInt(CartItem::getProductId));

                List<OrderItem> orderItems = new ArrayList<>();
                BigDecimal subtotal = BigDecimal.ZERO;
                BigDecimal totalVat = BigDecimal.ZERO;

                for (CartItem cartItem : lockedCartItems) {
                    LockedProduct product = lockAndValidateProduct(conn, cartItem.getProductId(), cartItem.getQuantity());

                    // CartService ile birebir aynı satır bazlı yuvarlama
                    BigDecimal lineSubtotal = cartService.calculateLineSubtotal(product.price, cartItem.getQuantity());
                    BigDecimal lineVat = cartService.calculateLineVat(lineSubtotal, product.vatRate);
                    BigDecimal lineTotal = lineSubtotal.add(lineVat).setScale(2, RoundingMode.HALF_UP);

                    subtotal = subtotal.add(lineSubtotal);
                    totalVat = totalVat.add(lineVat);

                    OrderItem oi = new OrderItem();
                    oi.setProductId(product.productId);
                    oi.setProductNameSnapshot(product.name);
                    oi.setQuantity(cartItem.getQuantity());
                    oi.setUnitPriceSnapshot(product.price);
                    oi.setVatRateSnapshot(product.vatRate);
                    oi.setLineTotal(lineTotal);
                    orderItems.add(oi);
                }

                subtotal = subtotal.setScale(2, RoundingMode.HALF_UP);
                totalVat = totalVat.setScale(2, RoundingMode.HALF_UP);
                BigDecimal subtotalPlusVat = subtotal.add(totalVat);

                // Ücretsiz kargo eşiği kuponsuz ara toplama göre kontrol edilir
                BigDecimal shippingFee = cartService.calculateShippingFee(subtotal);

                BigDecimal discountAmount = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
                if (userCouponId != null) {
                    UserCoupon lockedCoupon = couponDAO.getAndLockUserCoupon(conn, userId, userCouponId);
                    if (lockedCoupon == null) {
                        throw new IllegalStateException("Selected coupon is invalid, expired, already used, or does not belong to you.");
                    }
                    discountAmount = couponService.calculateDiscount(lockedCoupon.getCouponDetails(), subtotal, subtotalPlusVat);
                    boolean markedUsed = couponDAO.markCouponAsUsedAtomically(conn, userCouponId, userId);
                    if (!markedUsed) {
                        throw new IllegalStateException("Coupon could not be redeemed atomically.");
                    }
                }

                BigDecimal discountedItemsTotal = subtotalPlusVat.subtract(discountAmount);
                if (discountedItemsTotal.compareTo(BigDecimal.ZERO) < 0) {
                    discountedItemsTotal = BigDecimal.ZERO;
                }
                BigDecimal grandTotal = discountedItemsTotal.add(shippingFee).setScale(2, RoundingMode.HALF_UP);

                if (expectedGrandTotal.compareTo(grandTotal) != 0) {
                    throw new IllegalStateException(
                            "The cart total changed after the summary was shown. " +
                            "Review the updated total and confirm the order again."
                    );
                }

                Order order = new Order();
                order.setUserId(userId);
                order.setUserCouponId(userCouponId);
                order.setSubtotalAmount(subtotal);
                order.setVatAmount(totalVat);
                order.setShippingFee(shippingFee);
                order.setDiscountAmount(discountAmount);
                order.setTotalAmount(grandTotal);
                order.setPaymentMethod("COD");
                order.setStatus("DELIVERED");
                order.setDeliveryAddress(deliveryAddress.trim());

                int generatedOrderId = orderDAO.insertOrder(conn, order);
                order.setOrderId(generatedOrderId);
                order.setItems(orderItems);

                orderDAO.insertOrderItems(conn, generatedOrderId, orderItems);

                for (OrderItem oi : orderItems) {
                    boolean decremented = orderDAO.decrementStock(conn, oi.getProductId(), oi.getQuantity());
                    if (!decremented) {
                        throw new IllegalStateException("Stock update failed for product ID: " + oi.getProductId());
                    }
                }

                // Patronun kuralı: clearCart() dönüş değeri kontrol edilir; temizlenemezse commit edilmez
                boolean cartCleared = cartDAO.clearCart(conn, userId);
                if (!cartCleared) {
                    throw new SQLException("Failed to clear shopping cart after order creation.");
                }

                conn.commit();
                return order;
            } catch (Exception e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    private LockedProduct lockAndValidateProduct(Connection conn, int productId, int requestedQty) throws SQLException {
        if (requestedQty <= 0) {
            throw new IllegalArgumentException("Requested quantity must be positive (Product ID: " + productId + ").");
        }

        String sql = "SELECT product_id, name, price, vat_rate, stock, is_active " +
                     "FROM products WHERE product_id = ? FOR UPDATE";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, productId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalArgumentException("Product not found (ID: " + productId + ").");
                }
                if (!rs.getBoolean("is_active")) {
                    throw new IllegalStateException("Product is inactive and cannot be purchased: " + rs.getString("name"));
                }
                int stock = rs.getInt("stock");
                if (stock < requestedQty) {
                    throw new IllegalStateException("Insufficient stock for " + rs.getString("name") + " (Available: " + stock + ").");
                }

                LockedProduct lp = new LockedProduct();
                lp.productId = rs.getInt("product_id");
                lp.name = rs.getString("name");
                lp.price = rs.getBigDecimal("price");
                lp.vatRate = rs.getBigDecimal("vat_rate");
                return lp;
            }
        }
    }

    private static class LockedProduct {
        int productId;
        String name;
        BigDecimal price;
        BigDecimal vatRate;
    }
}
