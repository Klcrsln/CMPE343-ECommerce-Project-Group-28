package model;

import java.time.LocalDateTime;

public class UserCoupon {
    private int userCouponId;
    private int userId;
    private int couponId;
    private Integer sourceOrderId;
    private boolean isUsed;
    private LocalDateTime usedAt;
    private LocalDateTime assignedAt;
    private Coupon couponDetails;

    public UserCoupon() {}

    public int getUserCouponId() { return userCouponId; }
    public void setUserCouponId(int userCouponId) { this.userCouponId = userCouponId; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public int getCouponId() { return couponId; }
    public void setCouponId(int couponId) { this.couponId = couponId; }

    public Integer getSourceOrderId() { return sourceOrderId; }
    public void setSourceOrderId(Integer sourceOrderId) { this.sourceOrderId = sourceOrderId; }

    public boolean isUsed() { return isUsed; }
    public void setUsed(boolean used) { isUsed = used; }

    public LocalDateTime getUsedAt() { return usedAt; }
    public void setUsedAt(LocalDateTime usedAt) { this.usedAt = usedAt; }

    public LocalDateTime getAssignedAt() { return assignedAt; }
    public void setAssignedAt(LocalDateTime assignedAt) { this.assignedAt = assignedAt; }

    public Coupon getCouponDetails() { return couponDetails; }
    public void setCouponDetails(Coupon couponDetails) { this.couponDetails = couponDetails; }
}
