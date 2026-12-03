package dao;

import model.Rating;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Data access object for customer product ratings and aggregate rating updates.
 */
public class RatingDAO {

    /** Checks whether the user has purchased the specified product in any completed order. */
    public boolean hasUserPurchasedProduct(Connection conn, int userId, int productId) throws SQLException {
        String sql = "SELECT 1 FROM orders o " +
                     "JOIN order_items oi ON o.order_id = oi.order_id " +
                     "WHERE o.user_id = ? AND oi.product_id = ? LIMIT 1";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.setInt(2, productId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** Checks whether the user has already rated the specified product. */
    public boolean hasUserAlreadyRated(Connection conn, int userId, int productId) throws SQLException {
        String sql = "SELECT 1 FROM ratings WHERE user_id = ? AND product_id = ? LIMIT 1";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.setInt(2, productId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** Inserts a new rating record into the ratings table. */
    public void insertRating(Connection conn, Rating rating) throws SQLException {
        String sql = "INSERT INTO ratings (user_id, product_id, score, comment) VALUES (?, ?, ?, ?)";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, rating.getUserId());
            stmt.setInt(2, rating.getProductId());
            stmt.setInt(3, rating.getScore());
            if (rating.getComment() == null || rating.getComment().trim().isEmpty()) {
                stmt.setNull(4, Types.VARCHAR);
            } else {
                stmt.setString(4, rating.getComment().trim());
            }
            stmt.executeUpdate();
        }
    }

    /** Recalculates and updates rating_avg and rating_count on the products table. */
    public void updateProductAggregateRating(Connection conn, int productId) throws SQLException {
        String sql = "UPDATE products p SET " +
                     "p.rating_count = (SELECT COUNT(*) FROM ratings r WHERE r.product_id = ?), " +
                     "p.rating_avg = COALESCE((SELECT ROUND(AVG(r.score), 2) FROM ratings r WHERE r.product_id = ?), 0.00) " +
                     "WHERE p.product_id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, productId);
            stmt.setInt(2, productId);
            stmt.setInt(3, productId);
            stmt.executeUpdate();
        }
    }

    /** Lists all distinct products purchased by a user along with whether they have rated each. */
    public List<Rating> getPurchasedProductsForRating(Connection conn, int userId) throws SQLException {
        List<Rating> list = new ArrayList<>();
        String sql = "SELECT DISTINCT oi.product_id, oi.product_name, r.score, r.comment " +
                     "FROM orders o " +
                     "JOIN order_items oi ON o.order_id = oi.order_id " +
                     "LEFT JOIN ratings r ON r.user_id = o.user_id AND r.product_id = oi.product_id " +
                     "WHERE o.user_id = ? ORDER BY oi.product_id ASC";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Rating item = new Rating();
                    item.setUserId(userId);
                    item.setProductId(rs.getInt("product_id"));
                    item.setProductName(rs.getString("product_name"));
                    int score = rs.getInt("score");
                    if (!rs.wasNull()) {
                        item.setScore(score);
                        item.setComment(rs.getString("comment"));
                    }
                    list.add(item);
                }
            }
        }
        return list;
    }
}
