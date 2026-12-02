package dao;

import model.Coupon;
import model.UserCoupon;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class CouponDAO {

    public List<UserCoupon> getAvailableUserCoupons(Connection conn, int userId) throws SQLException {
        List<UserCoupon> list = new ArrayList<>();
        String sql = "SELECT uc.user_coupon_id, uc.user_id, uc.coupon_id, uc.source_order_id, uc.is_used, uc.won_at, " +
                     "c.coupon_code, c.discount_type, c.discount_value " +
                     "FROM user_coupons uc " +
                     "JOIN coupons c ON uc.coupon_id = c.coupon_id " +
                     "WHERE uc.user_id = ? AND uc.is_used = FALSE";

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

    public UserCoupon getAndLockUserCoupon(Connection conn, int userId, int userCouponId) throws SQLException {
        String sql = "SELECT uc.user_coupon_id, uc.user_id, uc.coupon_id, uc.source_order_id, uc.is_used, uc.won_at, " +
                     "c.coupon_code, c.discount_type, c.discount_value " +
                     "FROM user_coupons uc " +
                     "JOIN coupons c ON uc.coupon_id = c.coupon_id " +
                     "WHERE uc.user_coupon_id = ? AND uc.user_id = ? AND uc.is_used = FALSE " +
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

    public boolean markCouponAsUsedAtomically(Connection conn, int userCouponId, int userId) throws SQLException {
        String sql = "UPDATE user_coupons SET is_used = TRUE, used_at = NOW() " +
                     "WHERE user_coupon_id = ? AND user_id = ? AND is_used = FALSE";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userCouponId);
            stmt.setInt(2, userId);
            return stmt.executeUpdate() == 1;
        }
    }

    public List<Coupon> getAllCoupons(Connection conn) throws SQLException {
        List<Coupon> coupons = new ArrayList<>();
        String sql = "SELECT coupon_id, coupon_code, discount_type, discount_value FROM coupons";
        try (PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                Coupon c = new Coupon();
                c.setCouponId(rs.getInt("coupon_id"));
                c.setCode(rs.getString("coupon_code"));
                c.setDiscountType(rs.getString("discount_type"));
                c.setDiscountValue(rs.getBigDecimal("discount_value"));
                coupons.add(c);
            }
        }
        return coupons;
    }

    public boolean assignCouponToUserOncePerOrder(Connection conn, int userId, int couponId, int sourceOrderId) throws SQLException {
        String sql = "INSERT INTO user_coupons (user_id, coupon_id, source_order_id, is_used) " +
                     "VALUES (?, ?, ?, FALSE)";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.setInt(2, couponId);
            stmt.setInt(3, sourceOrderId);
            return stmt.executeUpdate() == 1;
        }
    }

    private UserCoupon mapUserCoupon(ResultSet rs) throws SQLException {
        Coupon coupon = new Coupon();
        coupon.setCouponId(rs.getInt("coupon_id"));
        coupon.setCode(rs.getString("coupon_code"));
        coupon.setDiscountType(rs.getString("discount_type"));
        coupon.setDiscountValue(rs.getBigDecimal("discount_value"));
        coupon.setActive(true);

        UserCoupon uc = new UserCoupon();
        uc.setUserCouponId(rs.getInt("user_coupon_id"));
        uc.setUserId(rs.getInt("user_id"));
        uc.setCouponId(rs.getInt("coupon_id"));
        int srcOrder = rs.getInt("source_order_id");
        if (!rs.wasNull()) uc.setSourceOrderId(srcOrder);
        uc.setUsed(rs.getBoolean("is_used"));
        Timestamp wonAt = rs.getTimestamp("won_at");
        if (wonAt != null) uc.setAssignedAt(wonAt.toLocalDateTime());
        uc.setCouponDetails(coupon);
        return uc;
    }
}
