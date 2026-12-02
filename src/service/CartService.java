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

public class CartService {
    private final CartDAO cartDAO = new CartDAO();
    private static final BigDecimal FREE_SHIPPING_THRESHOLD = new BigDecimal("500.00");
    private static final BigDecimal STANDARD_SHIPPING_FEE = new BigDecimal("49.90");

    public void addToCart(int userId, int productId, int quantity) throws Exception {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be at least 1.");
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            int stock = getProductStock(conn, productId);
            int currentInCart = getCurrentQuantityInCart(conn, userId, productId);

            long totalRequested = (long) currentInCart + (long) quantity;
            if (totalRequested > Integer.MAX_VALUE || totalRequested > stock) {
                throw new IllegalStateException("Insufficient stock! Available stock: " + stock);
            }

            boolean affected = cartDAO.addOrUpdateItem(conn, userId, productId, quantity);
            if (!affected) {
                throw new SQLException("Failed to add item to cart.");
            }
        }
    }

    public void updateItemQuantity(int userId, int productId, int newQuantity) throws Exception {
        if (newQuantity < 0) {
            throw new IllegalArgumentException("Quantity cannot be negative! Enter 0 to remove the item.");
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            if (newQuantity == 0) {
                boolean removed = cartDAO.removeItem(conn, userId, productId);
                if (!removed) {
                    throw new IllegalArgumentException("Item not found in your cart.");
                }
                return;
            }

            int stock = getProductStock(conn, productId);
            if (newQuantity > stock) {
                throw new IllegalStateException("Insufficient stock! Maximum allowed: " + stock);
            }

            boolean updated = cartDAO.updateQuantity(conn, userId, productId, newQuantity);
            if (!updated) {
                throw new IllegalArgumentException("Item not found in your cart or could not be updated.");
            }
        }
    }

    public void removeFromCart(int userId, int productId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            boolean removed = cartDAO.removeItem(conn, userId, productId);
            if (!removed) {
                throw new IllegalArgumentException("Item not found in your cart.");
            }
        }
    }

    public List<CartItem> getCartItems(int userId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            return cartDAO.getCartItemsByUserId(conn, userId);
        }
    }

    public BigDecimal calculateSubtotal(List<CartItem> items) {
        BigDecimal subtotal = BigDecimal.ZERO;
        for (CartItem item : items) {
            BigDecimal lineTotal = item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity()));
            subtotal = subtotal.add(lineTotal);
        }
        return subtotal.setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal calculateTotalVat(List<CartItem> items) {
        BigDecimal totalVat = BigDecimal.ZERO;
        for (CartItem item : items) {
            BigDecimal lineTotal = item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity()));
            BigDecimal vatRateDecimal = item.getVatRate().divide(new BigDecimal("100"), 4, RoundingMode.HALF_UP);
            totalVat = totalVat.add(lineTotal.multiply(vatRateDecimal));
        }
        return totalVat.setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal calculateShippingFee(BigDecimal subtotal) {
        if (subtotal.compareTo(BigDecimal.ZERO) == 0 || subtotal.compareTo(FREE_SHIPPING_THRESHOLD) >= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return STANDARD_SHIPPING_FEE;
    }

    private int getProductStock(Connection conn, int productId) throws SQLException {
        String sql = "SELECT stock FROM products WHERE product_id = ? AND is_active = TRUE";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, productId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("stock");
                }
                throw new IllegalArgumentException("Product not found or inactive.");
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
