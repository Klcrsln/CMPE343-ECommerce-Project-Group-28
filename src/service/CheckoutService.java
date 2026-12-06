package service;

import dao.CartDAO;
import dao.CouponDAO;
import dao.OrderDAO;
import database.DatabaseConnection;
import model.CartItem;
import model.Coupon;
import model.Order;
import model.OrderItem;
import model.PriceQuote;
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

/**
 * Prices the cart and turns it into a Cash on Delivery order in one transaction.
 * A user's first order gets 5% off and free shipping.
 */
public class CheckoutService {

    private static final BigDecimal FIRST_ORDER_RATE = new BigDecimal("0.05");
    private static final BigDecimal MAX_ORDER_AMOUNT = new BigDecimal("99999999.99");

    private final CartDAO cartDAO = new CartDAO();
    private final OrderDAO orderDAO = new OrderDAO();
    private final CouponDAO couponDAO = new CouponDAO();
    private final CartService cartService = new CartService();
    private final CouponService couponService = new CouponService();

    /**
     * Checks whether the user has never ordered before.
     *
     * @param userId the user
     * @return true if the next order is the user's first
     * @throws SQLException on database failure
     */
    public boolean isFirstOrder(int userId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            return orderDAO.countOrders(conn, userId) == 0;
        }
    }

    /**
     * Calculates the price breakdown. Order: first-order discount, then coupon, then shipping.
     *
     * @param subtotal item prices excluding VAT
     * @param vat total VAT
     * @param coupon coupon to apply, or null
     * @param firstOrder true for the user's first order
     * @return price breakdown
     * @throws IllegalStateException if the coupon's minimum subtotal is not met
     */
    public PriceQuote quote(BigDecimal subtotal, BigDecimal vat, Coupon coupon, boolean firstOrder) {
        BigDecimal itemsTotal = subtotal.add(vat);
        BigDecimal firstOrderDiscount = firstOrder
                ? itemsTotal.multiply(FIRST_ORDER_RATE).setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2);
        BigDecimal afterFirst = itemsTotal.subtract(firstOrderDiscount);
        BigDecimal couponDiscount = couponService.calculateDiscount(coupon, subtotal, afterFirst);
        BigDecimal shipping = firstOrder ? BigDecimal.ZERO.setScale(2) : cartService.calculateShippingFee(subtotal);
        BigDecimal total = afterFirst.subtract(couponDiscount).add(shipping).setScale(2, RoundingMode.HALF_UP);
        return new PriceQuote(subtotal, vat, firstOrderDiscount, couponDiscount, shipping, total);
    }

    /**
     * Places the order: locks the cart, products and coupon, re-prices everything,
     * decreases stock, marks the coupon used and empties the cart. The order also gives one wheel spin.
     *
     * @param userId the buyer
     * @param userCouponId owned coupon to use, or null
     * @param deliveryAddress delivery address
     * @param expectedTotal total the user confirmed; the order fails if prices changed meanwhile
     * @return the saved order
     * @throws Exception if validation or saving fails (nothing is saved)
     */
    public Order processCheckout(int userId, Integer userCouponId, String deliveryAddress,
                                 BigDecimal expectedTotal) throws Exception {
        if (deliveryAddress == null || deliveryAddress.trim().isEmpty()) {
            throw new IllegalArgumentException("Delivery address cannot be empty.");
        }
        if (deliveryAddress.trim().length() > 500) {
            throw new IllegalArgumentException("Delivery address can be at most 500 characters.");
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                orderDAO.lockUser(conn, userId);
                boolean firstOrder = orderDAO.countOrders(conn, userId) == 0;

                List<CartItem> cartItems = cartDAO.lockAndGetCartItemsByUserId(conn, userId);
                if (cartItems.isEmpty()) {
                    throw new IllegalStateException("Cannot checkout with an empty cart.");
                }
                // Lock products in a fixed order to avoid deadlocks.
                cartItems.sort(Comparator.comparingInt(CartItem::getProductId));

                List<OrderItem> orderItems = new ArrayList<>();
                BigDecimal subtotal = BigDecimal.ZERO;
                BigDecimal vat = BigDecimal.ZERO;
                for (CartItem cartItem : cartItems) {
                    LockedProduct product = lockAndValidateProduct(conn, userId, cartItem.getProductId(), cartItem.getQuantity());
                    BigDecimal lineSubtotal = cartService.calculateLineSubtotal(product.price, cartItem.getQuantity());
                    BigDecimal lineVat = cartService.calculateLineVat(lineSubtotal, product.vatRate);
                    subtotal = subtotal.add(lineSubtotal);
                    vat = vat.add(lineVat);

                    OrderItem item = new OrderItem();
                    item.setProductId(product.productId);
                    item.setProductNameSnapshot(product.name);
                    item.setQuantity(cartItem.getQuantity());
                    item.setUnitPriceSnapshot(product.price);
                    item.setVatRateSnapshot(product.vatRate);
                    BigDecimal lineTotal = lineSubtotal.add(lineVat).setScale(2, RoundingMode.HALF_UP);
                    if (lineTotal.compareTo(MAX_ORDER_AMOUNT) > 0) {
                        throw new IllegalStateException("Line total for " + product.name + " exceeds the maximum supported amount.");
                    }
                    item.setLineTotal(lineTotal);
                    orderItems.add(item);
                }
                subtotal = subtotal.setScale(2, RoundingMode.HALF_UP);
                vat = vat.setScale(2, RoundingMode.HALF_UP);

                Coupon coupon = null;
                if (userCouponId != null) {
                    UserCoupon owned = couponDAO.getAndLockUserCoupon(conn, userId, userCouponId);
                    if (owned == null) {
                        throw new IllegalStateException("The selected coupon is no longer available.");
                    }
                    coupon = owned.getCouponDetails();
                }

                PriceQuote quote = quote(subtotal, vat, coupon, firstOrder);
                if (subtotal.compareTo(MAX_ORDER_AMOUNT) > 0
                        || vat.compareTo(MAX_ORDER_AMOUNT) > 0
                        || quote.getTotal().compareTo(MAX_ORDER_AMOUNT) > 0) {
                    throw new IllegalStateException("Order total exceeds the maximum supported amount.");
                }
                if (quote.getTotal().compareTo(expectedTotal) != 0) {
                    throw new IllegalStateException("Prices changed after the summary was shown. Please review and confirm again.");
                }
                if (userCouponId != null && !couponDAO.markCouponAsUsedAtomically(conn, userCouponId, userId)) {
                    throw new IllegalStateException("The coupon could not be redeemed.");
                }

                Order order = new Order();
                order.setUserId(userId);
                order.setUserCouponId(userCouponId);
                order.setSubtotalAmount(quote.getSubtotal());
                order.setVatAmount(quote.getVat());
                order.setShippingFee(quote.getShippingFee());
                order.setDiscountAmount(quote.getCouponDiscount());
                order.setFirstOrderDiscount(quote.getFirstOrderDiscount());
                order.setTotalAmount(quote.getTotal());
                order.setPaymentMethod("COD");
                order.setStatus("DELIVERED");
                order.setDeliveryAddress(deliveryAddress.trim());
                order.setOrderId(orderDAO.insertOrder(conn, order));
                order.setItems(orderItems);
                orderDAO.insertOrderItems(conn, order.getOrderId(), orderItems);

                for (OrderItem item : orderItems) {
                    if (!orderDAO.decrementStock(conn, item.getProductId(), item.getQuantity())) {
                        throw new IllegalStateException("Stock update failed for product ID " + item.getProductId() + ".");
                    }
                }
                if (!cartDAO.clearCart(conn, userId)) {
                    throw new SQLException("The cart could not be emptied.");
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

    private LockedProduct lockAndValidateProduct(Connection conn, int buyerId, int productId, int quantity) throws SQLException {
        String sql = "SELECT product_id, seller_id, name, price, vat_rate, stock, "
                + "(is_active = 1 AND EXISTS (SELECT 1 FROM users u WHERE u.user_id = products.seller_id AND u.role = 'SELLER')) AS is_active "
                + "FROM products WHERE product_id = ? FOR UPDATE";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, productId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalArgumentException("Product not found (ID: " + productId + ").");
                }
                if (rs.getInt("seller_id") == buyerId) {
                    throw new IllegalStateException("You cannot purchase your own product: " + rs.getString("name"));
                }
                if (!rs.getBoolean("is_active")) {
                    throw new IllegalStateException("Product is no longer sold: " + rs.getString("name"));
                }
                if (rs.getInt("stock") < quantity) {
                    throw new IllegalStateException("Insufficient stock for " + rs.getString("name")
                            + " (available: " + rs.getInt("stock") + ").");
                }
                LockedProduct product = new LockedProduct();
                product.productId = rs.getInt("product_id");
                product.name = rs.getString("name");
                product.price = rs.getBigDecimal("price");
                product.vatRate = rs.getBigDecimal("vat_rate");
                return product;
            }
        }
    }

    /** Product values read while the row is locked. */
    private static class LockedProduct {
        int productId;
        String name;
        BigDecimal price;
        BigDecimal vatRate;
    }
}
