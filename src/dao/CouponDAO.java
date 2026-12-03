
package dao;

import model.Coupon;
import model.UserCoupon;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class CouponDAO {

    public List<UserCoupon> getAvailableUserCoupons(Connection conn, int userId)
            throws SQLException {

        List<UserCoupon> list = new ArrayList<>();

        String sql =
                "SELECT uc.user_coupon_id, uc.user_id, uc.coupon_id, " +
                "uc.source_order_id, uc.is_used, uc.won_at AS assigned_at, " +
                "c.coupon_code AS code, c.discount_type, c.discount_value, " +
                "c.min_order_amount, c.valid_from, c.valid_until, c.is_active " +
                "FROM user_coupons uc " +
                "JOIN coupons c ON uc.coupon_id = c.coupon_id " +
                "WHERE uc.user_id = ? AND uc.is_used = FALSE " +
                "AND c.is_active = TRUE " +
                "AND (c.valid_from IS NULL OR c.valid_from <= NOW()) " +
                "AND (c.valid_until IS NULL OR c.valid_until >= NOW())";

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

    public UserCoupon getAndLockUserCoupon(
            Connection conn, int userId, int userCouponId)
            throws SQLException {

        String sql =
                "SELECT uc.user_coupon_id, uc.user_id, uc.coupon_id, " +
                "uc.source_order_id, uc.is_used, uc.won_at AS assigned_at, " +
                "c.coupon_code AS code, c.discount_type, c.discount_value, " +
                "c.min_order_amount, c.valid_from, c.valid_until, c.is_active " +
                "FROM user_coupons uc " +
                "JOIN coupons c ON uc.coupon_id = c.coupon_id " +
                "WHERE uc.user_coupon_id = ? " +
                "AND uc.user_id = ? " +
                "AND uc.is_used = FALSE " +
                "AND c.is_active = TRUE " +
                "AND (c.valid_from IS NULL OR c.valid_from <= NOW()) " +
                "AND (c.valid_until IS NULL OR c.valid_until >= NOW()) " +
                "FOR UPDATE";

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

    public List<Coupon> getAllActiveCoupons(Connection conn)
            throws SQLException {

        List<Coupon> coupons = new ArrayList<>();

        String sql =
                "SELECT coupon_id, coupon_code AS code, discount_type, " +
                "discount_value, min_order_amount, valid_from, valid_until, " +
                "is_active " +
                "FROM coupons " +
                "WHERE is_active = TRUE " +
                "AND (valid_from IS NULL OR valid_from <= NOW()) " +
                "AND (valid_until IS NULL OR valid_until >= NOW())";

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

                coupons.add(coupon);
            }
        }

        return coupons;
    }

    // Prevents assigning more than one coupon to the same order.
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

        UserCoupon userCoupon = new UserCoupon();

        userCoupon.setUserCouponId(rs.getInt("user_coupon_id"));
        userCoupon.setUserId(rs.getInt("user_id"));
        userCoupon.setCouponId(rs.getInt("coupon_id"));

        int sourceOrderId = rs.getInt("source_order_id");
        if (!rs.wasNull()) {
            userCoupon.setSourceOrderId(sourceOrderId);
        }

        userCoupon.setUsed(rs.getBoolean("is_used"));

        Timestamp assigned = rs.getTimestamp("assigned_at");
        if (assigned != null) {
            userCoupon.setAssignedAt(assigned.toLocalDateTime());
        }

        userCoupon.setCouponDetails(coupon);

        return userCoupon;
    }
}
