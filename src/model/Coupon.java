package model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * A discount coupon definition. Coupons with a wheel weight above zero can be won on the coupon wheel.
 */
public class Coupon {
    private int couponId;
    private String code;
    private String discountType;
    private BigDecimal discountValue;
    private BigDecimal minOrderAmount;
    private LocalDateTime validFrom;
    private LocalDateTime validUntil;
    private boolean isActive;
    private int wheelWeight;

    /** Creates an empty coupon; values are filled with setters. */
    public Coupon() {}

    /** @return coupon ID */
    public int getCouponId() { return couponId; }
    /** @param couponId coupon ID */
    public void setCouponId(int couponId) { this.couponId = couponId; }

    /** @return coupon code */
    public String getCode() { return code; }
    /** @param code coupon code */
    public void setCode(String code) { this.code = code; }

    /** @return PERCENT or FIXED */
    public String getDiscountType() { return discountType; }
    /** @param discountType PERCENT or FIXED */
    public void setDiscountType(String discountType) { this.discountType = discountType; }

    /** @return percentage or TL amount */
    public BigDecimal getDiscountValue() { return discountValue; }
    /** @param discountValue percentage or TL amount */
    public void setDiscountValue(BigDecimal discountValue) { this.discountValue = discountValue; }

    /** @return minimum subtotal required to use the coupon */
    public BigDecimal getMinOrderAmount() { return minOrderAmount; }
    /** @param minOrderAmount minimum subtotal required to use the coupon */
    public void setMinOrderAmount(BigDecimal minOrderAmount) { this.minOrderAmount = minOrderAmount; }

    /** @return start of validity, or null */
    public LocalDateTime getValidFrom() { return validFrom; }
    /** @param validFrom start of validity, or null */
    public void setValidFrom(LocalDateTime validFrom) { this.validFrom = validFrom; }

    /** @return end of validity, or null */
    public LocalDateTime getValidUntil() { return validUntil; }
    /** @param validUntil end of validity, or null */
    public void setValidUntil(LocalDateTime validUntil) { this.validUntil = validUntil; }

    /** @return true if the coupon is active */
    public boolean isActive() { return isActive; }
    /** @param active true if the coupon is active */
    public void setActive(boolean active) { isActive = active; }

    /** @return relative chance on the wheel (0 = not on the wheel) */
    public int getWheelWeight() { return wheelWeight; }
    /** @param wheelWeight relative chance on the wheel */
    public void setWheelWeight(int wheelWeight) { this.wheelWeight = wheelWeight; }

    /** @return true if this is a percentage coupon */
    public boolean isPercent() {
        return "PERCENT".equalsIgnoreCase(discountType);
    }

    /**
     * Returns a short human-readable discount, e.g. "%10" or "25 TL".
     *
     * @return discount label
     */
    public String getDiscountLabel() {
        String value = discountValue.stripTrailingZeros().toPlainString();
        return isPercent() ? "%" + value : value + " TL";
    }
}
