package service;

import dao.CartDAO;
import database.DatabaseConnection;
import model.CartItem;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/**
 * Business logic for managing a user's shopping cart and calculating item totals, VAT and shipping fees.
 */
public class CartService {

    private final CartDAO cartDAO = new CartDAO();
    private static final BigDecimal FREE_SHIPPING_THRESHOLD = new BigDecimal("500.00");
    private static final BigDecimal STANDARD_SHIPPING_FEE = new BigDecimal("49.90");

    private void validateIds(int userId, int productId) {
        if (userId <= 0) {
            throw new IllegalArgumentException("Invalid user ID.");
        }
        if (productId <= 0) {
            throw new IllegalArgumentException("Invalid product ID.");
        }
    }

    /**
     * Adds the requested quantity of an active product to the user's cart after checking available stock.
     *
     * @param userId ID of the signed-in user
     * @param productId ID of the product to add
     * @param quantity positive quantity to add
     * @throws Exception if validation fails, stock is insufficient, or a database error occurs
     */
    public void addToCart(int userId, int productId, int quantity) throws Exception {
        validateIds(userId, productId);
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be at least 1.");
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            int stock = getProductStockForBuyer(conn, userId, productId);
            int currentInCart = getCurrentQuantityInCart(conn, userId, productId);

            long totalRequested = (long) currentInCart + (long) quantity;
            if (totalRequested > Integer.MAX_VALUE || totalRequested > stock) {
                String inCartNote = currentInCart > 0 ? " (already in your cart: " + currentInCart + ")" : "";
                throw new IllegalStateException("Insufficient stock! Available stock: " + stock + inCartNote);
            }

            boolean affected = cartDAO.addOrUpdateItem(conn, userId, productId, quantity);
            if (!affected) {
                throw new SQLException("Failed to add item to cart.");
            }
        }
    }

    /**
     * Updates the quantity of an item in the cart, or removes it when {@code newQuantity} is zero.
     *
     * @param userId ID of the signed-in user
     * @param productId ID of the product to update
     * @param newQuantity new quantity (0 removes the item)
     * @throws Exception if validation fails, stock is insufficient, or a database error occurs
     */
    public void updateItemQuantity(int userId, int productId, int newQuantity) throws Exception {
        validateIds(userId, productId);

        if (newQuantity < 0) {
            throw new IllegalArgumentException(
                "Quantity cannot be negative! Enter 0 to remove the item."
            );
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            if (!cartDAO.itemExists(conn, userId, productId)) {
                throw new IllegalArgumentException(
                    "Product ID " + productId + " is not in your cart."
                );
            }

            if (newQuantity == 0) {
                boolean removed = cartDAO.removeItem(conn, userId, productId);
                if (!removed) {
                    throw new SQLException("Failed to remove item from cart.");
                }
                return;
            }

            int stock = getProductStock(conn, productId);
            if (newQuantity > stock) {
                throw new IllegalStateException(
                    "Insufficient stock! Maximum available: " + stock
                );
            }

            boolean updated = cartDAO.updateQuantity(conn, userId, productId, newQuantity);
            if (!updated) {
                throw new SQLException("Failed to update cart item quantity.");
            }
        }
    }

    /**
     * Removes a product from the user's cart.
     *
     * @param userId ID of the signed-in user
     * @param productId ID of the product to remove
     * @throws SQLException on database failure
     */
    public void removeFromCart(int userId, int productId) throws SQLException {
        validateIds(userId, productId);
        try (Connection conn = DatabaseConnection.getConnection()) {
            boolean removed = cartDAO.removeItem(conn, userId, productId);
            if (!removed) {
                throw new IllegalArgumentException("Product ID " + productId + " was not found in your cart.");
            }
        }
    }

    /**
     * Returns all items currently in the user's cart.
     *
     * @param userId ID of the signed-in user
     * @return list of cart items
     * @throws SQLException on database failure
     */
    public List<CartItem> getCartItems(int userId) throws SQLException {
        if (userId <= 0) {
            throw new IllegalArgumentException("Invalid user ID.");
        }
        try (Connection conn = DatabaseConnection.getConnection()) {
            return cartDAO.getCartItemsByUserId(conn, userId);
        }
    }

    /**
     * Calculates the pre-VAT subtotal for a single cart line.
     *
     * @param unitPrice unit price excluding VAT
     * @param quantity item quantity
     * @return line subtotal rounded to 2 decimal places
     */
    public BigDecimal calculateLineSubtotal(BigDecimal unitPrice, int quantity) {
        return unitPrice.multiply(BigDecimal.valueOf(quantity)).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Calculates the VAT amount for a single cart line.
     *
     * @param lineSubtotal line subtotal excluding VAT
     * @param vatRate VAT percentage (e.g. 20.00 for 20%)
     * @return VAT amount rounded to 2 decimal places
     */
    public BigDecimal calculateLineVat(BigDecimal lineSubtotal, BigDecimal vatRate) {
        BigDecimal vatRateDecimal = vatRate.divide(new BigDecimal("100"), 6, RoundingMode.HALF_UP);
        return lineSubtotal.multiply(vatRateDecimal).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Calculates the combined pre-VAT subtotal for all cart items.
     *
     * @param items list of cart items
     * @return total subtotal rounded to 2 decimal places
     */
    public BigDecimal calculateSubtotal(List<CartItem> items) {
        BigDecimal subtotal = BigDecimal.ZERO;
        for (CartItem item : items) {
            if (item.isActive()) {
                subtotal = subtotal.add(calculateLineSubtotal(item.getUnitPrice(), item.getQuantity()));
            }
        }
        return subtotal.setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Calculates the combined VAT for all cart items.
     *
     * @param items list of cart items
     * @return total VAT rounded to 2 decimal places
     */
    public BigDecimal calculateTotalVat(List<CartItem> items) {
        BigDecimal totalVat = BigDecimal.ZERO;
        for (CartItem item : items) {
            if (item.isActive()) {
                BigDecimal lineSub = calculateLineSubtotal(item.getUnitPrice(), item.getQuantity());
                totalVat = totalVat.add(calculateLineVat(lineSub, item.getVatRate()));
            }
        }
        return totalVat.setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Calculates the shipping fee based on the free-shipping threshold (500.00 TL).
     *
     * @param subtotal cart subtotal excluding VAT
     * @return 0.00 TL if empty or above threshold, otherwise standard shipping fee
     */
    public BigDecimal calculateShippingFee(BigDecimal subtotal) {
        if (subtotal.compareTo(BigDecimal.ZERO) == 0 || subtotal.compareTo(FREE_SHIPPING_THRESHOLD) >= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return STANDARD_SHIPPING_FEE;
    }

    private int getProductStockForBuyer(Connection conn, int userId, int productId) throws SQLException {
        String sql = "SELECT p.stock, p.seller_id FROM products p JOIN users u ON u.user_id = p.seller_id "
                + "WHERE p.product_id = ? AND p.is_active = TRUE AND u.role = 'SELLER'";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, productId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    if (rs.getInt("seller_id") == userId) {
                        throw new IllegalStateException("You cannot purchase your own product.");
                    }
                    return rs.getInt("stock");
                }
                throw new IllegalArgumentException("Product ID " + productId + " not found or inactive.");
            }
        }
    }

    private int getProductStock(Connection conn, int productId) throws SQLException {
        String sql = "SELECT p.stock FROM products p JOIN users u ON u.user_id = p.seller_id "
                + "WHERE p.product_id = ? AND p.is_active = TRUE AND u.role = 'SELLER'";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, productId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("stock");
                }
                throw new IllegalArgumentException("Product ID " + productId + " not found or inactive.");
            }
        }
    }

    private int getCurrentQuantityInCart(Connection conn, int userId, int productId) throws SQLException {
        String sql = "SELECT quantity FROM cart_items WHERE user_id = ? AND product_id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.setInt(2, productId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? rs.getInt("quantity") : 0;
            }
        }
    }
}
