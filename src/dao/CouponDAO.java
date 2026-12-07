
package dao;

import model.Coupon;
import model.UserCoupon;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Database access object for coupon definitions, owned user vouchers and Lucky Wheel spins.
 */
public class CouponDAO {

    private static final String USER_COUPON_SELECT =
            "SELECT uc.user_coupon_id, uc.user_id, uc.coupon_id, uc.source_order_id, "
            + "uc.is_used, uc.won_at AS assigned_at, uc.used_at, "
            + "c.coupon_code AS code, c.discount_type, c.discount_value, c.min_order_amount, "
            + "c.valid_from, c.valid_until, c.is_active, c.wheel_weight "
            + "FROM user_coupons uc JOIN coupons c ON uc.coupon_id = c.coupon_id ";

    private static final String VALID_NOW =
            "c.is_active = TRUE "
            + "AND (c.valid_from IS NULL OR c.valid_from <= NOW()) "
            + "AND (c.valid_until IS NULL OR c.valid_until >= NOW()) ";

    /**
     * Lists unused, currently valid coupons owned by a user.
     *
     * @param conn open database connection
     * @param userId coupon owner's user ID
     * @return available user coupons
     * @throws SQLException on database failure
     */
    public List<UserCoupon> getAvailableUserCoupons(Connection conn, int userId) throws SQLException {
        String sql = USER_COUPON_SELECT + "WHERE uc.user_id = ? AND uc.is_used = FALSE AND "
                + VALID_NOW + "ORDER BY uc.user_coupon_id";
        return queryUserCoupons(conn, sql, userId);
    }

    /**
     * Lists the coupons the user has won, newest first.
     *
     * @param conn open connection
     * @param userId the coupon owner
     * @return owned coupons, including used coupons
     * @throws SQLException if the coupons cannot be read
     */
    public List<UserCoupon> getAllUserCoupons(Connection conn, int userId) throws SQLException {
        return queryUserCoupons(conn, USER_COUPON_SELECT + "WHERE uc.user_id = ? ORDER BY uc.user_coupon_id DESC", userId);
    }

    private List<UserCoupon> queryUserCoupons(Connection conn, String sql, int userId) throws SQLException {
        List<UserCoupon> list = new ArrayList<>();
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapUserCoupon(rs));
                }
            }
        }

        return list;
    }

    /**
     * Locks and returns an unused, currently valid owned coupon for atomic checkout redemption.
     *
     * @param conn open transactional connection
     * @param userId coupon owner's user ID
     * @param userCouponId target {@code user_coupons} ID
     * @return locked coupon, or {@code null} if unavailable
     * @throws SQLException on database failure
     */
    public UserCoupon getAndLockUserCoupon(
            Connection conn, int userId, int userCouponId)
            throws SQLException {

        String sql = USER_COUPON_SELECT + "WHERE uc.user_coupon_id = ? AND uc.user_id = ? "
                + "AND uc.is_used = FALSE AND " + VALID_NOW + "FOR UPDATE";

        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userCouponId);
            stmt.setInt(2, userId);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapUserCoupon(rs);
                }

                return null;
            }
        }
    }

    /**
     * Marks an owned coupon as used only if it is still unused.
     *
     * @param conn open transactional connection
     * @param userCouponId target {@code user_coupons} ID
     * @param userId coupon owner's user ID
     * @return true if the coupon was marked used
     * @throws SQLException on database failure
     */
    public boolean markCouponAsUsedAtomically(
            Connection conn, int userCouponId, int userId)
            throws SQLException {

        String sql =
                "UPDATE user_coupons " +
                "SET is_used = TRUE, used_at = NOW() " +
                "WHERE user_coupon_id = ? " +
                "AND user_id = ? " +
                "AND is_used = FALSE";

        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userCouponId);
            stmt.setInt(2, userId);

            return stmt.executeUpdate() == 1;
        }
    }

    /**
     * Lists currently valid prizes with a positive wheel weight.
     *
     * @param conn open connection
     * @return active wheel prizes, highest weight first
     * @throws SQLException if the wheel prizes cannot be read
     */
    public List<Coupon> getWheelCoupons(Connection conn) throws SQLException {

        List<Coupon> coupons = new ArrayList<>();

        String sql =
                "SELECT coupon_id, coupon_code AS code, discount_type, " +
                "discount_value, min_order_amount, valid_from, valid_until, " +
                "is_active, wheel_weight FROM coupons " +
                "WHERE wheel_weight > 0 AND is_active = TRUE " +
                "AND (valid_from IS NULL OR valid_from <= NOW()) " +
                "AND (valid_until IS NULL OR valid_until >= NOW()) " +
                "ORDER BY wheel_weight DESC, coupon_id";

        try (PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                Coupon coupon = new Coupon();

                coupon.setCouponId(rs.getInt("coupon_id"));
                coupon.setCode(rs.getString("code"));
                coupon.setDiscountType(rs.getString("discount_type"));
                coupon.setDiscountValue(
                        rs.getBigDecimal("discount_value")
                );
                coupon.setMinOrderAmount(
                        rs.getBigDecimal("min_order_amount")
                );

                Timestamp validFrom = rs.getTimestamp("valid_from");
                if (validFrom != null) {
                    coupon.setValidFrom(validFrom.toLocalDateTime());
                }

                Timestamp validUntil = rs.getTimestamp("valid_until");
                if (validUntil != null) {
                    coupon.setValidUntil(validUntil.toLocalDateTime());
                }

                coupon.setActive(rs.getBoolean("is_active"));
                coupon.setWheelWeight(rs.getInt("wheel_weight"));

                coupons.add(coupon);
            }
        }

        return coupons;
    }

    /**
     * Counts the user's unused wheel spins (one per completed order that has not been spun).
     *
     * @param conn open connection
     * @param userId the user
     * @return number of spins available
     * @throws SQLException on database failure
     */
    public int countAvailableSpins(Connection conn, int userId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM orders WHERE user_id = ? AND wheel_spun = FALSE";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    /**
     * Locks the user's oldest order whose spin has not been used yet.
     *
     * @param conn open connection inside a transaction
     * @param userId the user
     * @return the order ID, or null if the user has no spins
     * @throws SQLException on database failure
     */
    public Integer lockOldestUnspunOrder(Connection conn, int userId) throws SQLException {
        String sql = "SELECT order_id FROM orders WHERE user_id = ? AND wheel_spun = FALSE "
                + "ORDER BY order_id LIMIT 1 FOR UPDATE";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? rs.getInt(1) : null;
            }
        }
    }

    /**
     * Uses an order's wheel spin.
     *
     * @param conn open connection inside a transaction
     * @param orderId the order
     * @return true if the spin was still unused
     * @throws SQLException on database failure
     */
    public boolean markOrderSpun(Connection conn, int orderId) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement(
                "UPDATE orders SET wheel_spun = TRUE WHERE order_id = ? AND wheel_spun = FALSE")) {
            stmt.setInt(1, orderId);
            return stmt.executeUpdate() == 1;
        }
    }

    /**
     * Assigns a won coupon to a user for a given order at most once.
     *
     * @param conn open transactional connection
     * @param userId winner's user ID
     * @param couponId won coupon definition ID
     * @param sourceOrderId qualifying completed order ID
     * @return true if the coupon was assigned
     * @throws SQLException on database failure
     */
    public boolean assignCouponToUserOncePerOrder(
            Connection conn, int userId, int couponId, int sourceOrderId)
            throws SQLException {

        String sql =
                "INSERT INTO user_coupons " +
                "(user_id, coupon_id, source_order_id, is_used) " +
                "SELECT ?, ?, ?, FALSE FROM DUAL " +
                "WHERE NOT EXISTS " +
                "(SELECT 1 FROM user_coupons WHERE source_order_id = ?)";

        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.setInt(2, couponId);
            stmt.setInt(3, sourceOrderId);
            stmt.setInt(4, sourceOrderId);

            return stmt.executeUpdate() == 1;
        }
    }

    private UserCoupon mapUserCoupon(ResultSet rs) throws SQLException {

        Coupon coupon = new Coupon();

        coupon.setCouponId(rs.getInt("coupon_id"));
        coupon.setCode(rs.getString("code"));
        coupon.setDiscountType(rs.getString("discount_type"));
        coupon.setDiscountValue(rs.getBigDecimal("discount_value"));
        coupon.setMinOrderAmount(rs.getBigDecimal("min_order_amount"));

        Timestamp validFrom = rs.getTimestamp("valid_from");
        if (validFrom != null) {
            coupon.setValidFrom(validFrom.toLocalDateTime());
        }

        Timestamp validUntil = rs.getTimestamp("valid_until");
        if (validUntil != null) {
            coupon.setValidUntil(validUntil.toLocalDateTime());
        }

        coupon.setActive(rs.getBoolean("is_active"));
        coupon.setWheelWeight(rs.getInt("wheel_weight"));

        UserCoupon userCoupon = new UserCoupon();

        userCoupon.setUserCouponId(rs.getInt("user_coupon_id"));
        userCoupon.setUserId(rs.getInt("user_id"));
        userCoupon.setCouponId(rs.getInt("coupon_id"));

        int sourceOrderId = rs.getInt("source_order_id");
        if (!rs.wasNull()) {
            userCoupon.setSourceOrderId(sourceOrderId);
        }

        userCoupon.setUsed(rs.getBoolean("is_used"));
        Timestamp used = rs.getTimestamp("used_at");
        if (used != null) {
            userCoupon.setUsedAt(used.toLocalDateTime());
        }

        Timestamp assigned = rs.getTimestamp("assigned_at");
        if (assigned != null) {
            userCoupon.setAssignedAt(assigned.toLocalDateTime());
        }

        userCoupon.setCouponDetails(coupon);

        return userCoupon;
    }
}
