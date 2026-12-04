package service;

import dao.CouponDAO;
import database.DatabaseConnection;
import model.Coupon;
import model.UserCoupon;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Random;

/**
 * Coupon rules: discount calculation, the user's coupons and the weighted coupon wheel.
 * Every completed order gives one wheel spin, and every spin is guaranteed to win a coupon.
 */
public class CouponService {

    private final CouponDAO couponDAO = new CouponDAO();
    private final Random random = new Random();

    /**
     * Lists the user's unused, currently valid coupons.
     *
     * @param userId the user
     * @return usable coupons
     * @throws SQLException on database failure
     */
    public List<UserCoupon> getUserAvailableCoupons(int userId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            return couponDAO.getAvailableUserCoupons(conn, userId);
        }
    }

    /**
     * Lists every coupon the user has won.
     *
     * @param userId the user
     * @return all owned coupons, newest first
     * @throws SQLException on database failure
     */
    public List<UserCoupon> getAllUserCoupons(int userId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            return couponDAO.getAllUserCoupons(conn, userId);
        }
    }

    /**
     * Lists the prizes on the wheel.
     *
     * @return wheel coupons, highest chance first
     * @throws SQLException on database failure
     */
    public List<Coupon> getWheelCoupons() throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            return couponDAO.getWheelCoupons(conn);
        }
    }

    /**
     * Returns how many wheel spins the user can use.
     *
     * @param userId the user
     * @return available spins
     * @throws SQLException on database failure
     */
    public int countAvailableSpins(int userId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            return couponDAO.countAvailableSpins(conn, userId);
        }
    }

    /**
     * Calculates a coupon's discount. Percentage coupons apply to the given amount;
     * the discount never exceeds that amount.
     *
     * @param coupon the coupon, or null
     * @param subtotal item subtotal used for the minimum-order rule
     * @param amount amount the discount applies to
     * @return discount amount
     * @throws IllegalStateException if the subtotal is below the coupon's minimum
     */
    public BigDecimal calculateDiscount(Coupon coupon, BigDecimal subtotal, BigDecimal amount) {
        if (coupon == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        if (coupon.getMinOrderAmount() != null && subtotal.compareTo(coupon.getMinOrderAmount()) < 0) {
            throw new IllegalStateException("This coupon needs a subtotal of at least "
                    + coupon.getMinOrderAmount() + " TL.");
        }

        BigDecimal discount;
        if (coupon.isPercent()) {
            BigDecimal rate = coupon.getDiscountValue().divide(new BigDecimal("100"), 6, RoundingMode.HALF_UP);
            discount = amount.multiply(rate);
        } else {
            discount = coupon.getDiscountValue();
        }
        return discount.min(amount).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Uses one of the user's spins and awards a coupon chosen by the wheel weights.
     *
     * @param userId the user
     * @return the coupon won
     * @throws IllegalStateException if the user has no spins or the wheel has no prizes
     * @throws SQLException on database failure
     */
    public Coupon spinWheel(int userId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Integer orderId = couponDAO.lockOldestUnspunOrder(conn, userId);
                if (orderId == null) {
                    throw new IllegalStateException("You have no wheel spins. Complete an order to earn one.");
                }
                List<Coupon> prizes = couponDAO.getWheelCoupons(conn);
                if (prizes.isEmpty()) {
                    throw new IllegalStateException("The wheel has no prizes right now. Your spin was kept.");
                }

                Coupon won = pickWeighted(prizes);
                if (!couponDAO.markOrderSpun(conn, orderId)
                        || !couponDAO.assignCouponToUserOncePerOrder(conn, userId, won.getCouponId(), orderId)) {
                    throw new IllegalStateException("This spin was already used. Please try again.");
                }
                conn.commit();
                return won;
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    /**
     * Picks a coupon at random; a coupon with weight 40 is twice as likely as one with weight 20.
     */
    private Coupon pickWeighted(List<Coupon> prizes) {
        int total = 0;
        for (Coupon c : prizes) {
            total += c.getWheelWeight();
        }
        int ticket = random.nextInt(total);
        for (Coupon c : prizes) {
            ticket -= c.getWheelWeight();
            if (ticket < 0) {
                return c;
            }
        }
        return prizes.get(prizes.size() - 1);
    }
}
