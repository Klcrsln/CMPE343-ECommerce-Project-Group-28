package service;

import dao.CouponDAO;
import database.DatabaseConnection;
import model.Coupon;
import model.UserCoupon;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Random;

public class CouponService {
    private final CouponDAO couponDAO = new CouponDAO();
    private final Random random = new Random();

    public List<UserCoupon> getUserAvailableCoupons(int userId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            return couponDAO.getAvailableUserCoupons(conn, userId);
        }
    }

    // Patronun kuralı: Kupon indirimi ara toplam + KDV üzerinden hesaplanır ve toplamı 0'ın altına düşürmez
    public BigDecimal calculateDiscount(Coupon coupon, BigDecimal subtotal, BigDecimal subtotalPlusVat) {
        if (coupon == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        if (coupon.getMinOrderAmount() != null && subtotal.compareTo(coupon.getMinOrderAmount()) < 0) {
            throw new IllegalStateException("Minimum order subtotal for this coupon is " + coupon.getMinOrderAmount() + " TL.");
        }

        BigDecimal discount;
        if ("PERCENT".equalsIgnoreCase(coupon.getDiscountType())) {
            BigDecimal rate = coupon.getDiscountValue().divide(new BigDecimal("100"), 4, RoundingMode.HALF_UP);
            discount = subtotalPlusVat.multiply(rate);
        } else {
            discount = coupon.getDiscountValue();
        }

        if (discount.compareTo(subtotalPlusVat) > 0) {
            discount = subtotalPlusVat;
        }
        if (discount.compareTo(BigDecimal.ZERO) < 0) {
            discount = BigDecimal.ZERO;
        }
        return discount.setScale(2, RoundingMode.HALF_UP);
    }

    // Patronun kuralı: Sipariş sonrası çark hakkının atomik işlenmesi ve source_order_id ile kayıt
    public Coupon spinCouponWheel(int userId, int orderId) throws Exception {
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                // Atomik güncelleme: sadece henüz çevrilmemişse ve kullanıcıya aitse günceller
                String atomicWheelSql = "UPDATE orders SET wheel_spun = TRUE WHERE order_id = ? AND user_id = ? AND wheel_spun = FALSE";
                try (PreparedStatement stmt = conn.prepareStatement(atomicWheelSql)) {
                    stmt.setInt(1, orderId);
                    stmt.setInt(2, userId);
                    if (stmt.executeUpdate() != 1) {
                        throw new IllegalStateException("Wheel already spun or order not found!");
                    }
                }

                List<Coupon> activeCoupons = couponDAO.getAllActiveCoupons(conn);
                if (activeCoupons.isEmpty()) {
                    conn.commit();
                    return null;
                }

                if (random.nextInt(100) < 75) {
                    Coupon won = activeCoupons.get(random.nextInt(activeCoupons.size()));
                    boolean assigned = couponDAO.assignCouponToUser(conn, userId, won.getCouponId(), orderId);
                    if (!assigned) {
                        throw new SQLException("Failed to assign won coupon to user.");
                    }
                    conn.commit();
                    return won;
                }

                conn.commit();
                return null;
            } catch (Exception e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }
}
