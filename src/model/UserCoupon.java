package model;

import java.time.LocalDateTime;

/**
 * Represents a coupon owned by a specific user (won via the coupon wheel).
 */
public class UserCoupon {
    private int userCouponId;
    private int userId;
    private int couponId;
    private Integer sourceOrderId;
    private boolean isUsed;
    private LocalDateTime usedAt;
    private LocalDateTime assignedAt;
    private Coupon couponDetails;

    /** Creates an empty user coupon record. */
    public UserCoupon() {}

    /** @return unique user-coupon ID */
    public int getUserCouponId() { return userCouponId; }
    /** @param userCouponId unique user-coupon ID */
    public void setUserCouponId(int userCouponId) { this.userCouponId = userCouponId; }

    /** @return owner's user ID */
    public int getUserId() { return userId; }
    /** @param userId owner's user ID */
    public void setUserId(int userId) { this.userId = userId; }

    /** @return referenced coupon definition ID */
    public int getCouponId() { return couponId; }
    /** @param couponId referenced coupon definition ID */
    public void setCouponId(int couponId) { this.couponId = couponId; }

    /** @return order ID whose wheel spin awarded this coupon */
    public Integer getSourceOrderId() { return sourceOrderId; }
    /** @param sourceOrderId order ID whose wheel spin awarded this coupon */
    public void setSourceOrderId(Integer sourceOrderId) { this.sourceOrderId = sourceOrderId; }

    /** @return true if this coupon has already been redeemed */
    public boolean isUsed() { return isUsed; }
    /** @param used true if this coupon has already been redeemed */
    public void setUsed(boolean used) { isUsed = used; }

    /** @return timestamp when the coupon was redeemed, or null */
    public LocalDateTime getUsedAt() { return usedAt; }
    /** @param usedAt timestamp when the coupon was redeemed, or null */
    public void setUsedAt(LocalDateTime usedAt) { this.usedAt = usedAt; }

    /** @return timestamp when the coupon was won */
    public LocalDateTime getAssignedAt() { return assignedAt; }
    /** @param assignedAt timestamp when the coupon was won */
    public void setAssignedAt(LocalDateTime assignedAt) { this.assignedAt = assignedAt; }

    /** @return underlying coupon definition */
    public Coupon getCouponDetails() { return couponDetails; }
    /** @param couponDetails underlying coupon definition */
    public void setCouponDetails(Coupon couponDetails) { this.couponDetails = couponDetails; }
}
