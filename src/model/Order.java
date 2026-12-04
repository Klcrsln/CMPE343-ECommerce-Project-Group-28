package model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Represents a completed Cash on Delivery (COD) order, its totals, discounts and line items.
 */
public class Order {
    private int orderId;
    private int userId;
    private Integer userCouponId;
    private BigDecimal subtotalAmount;
    private BigDecimal vatAmount;
    private BigDecimal shippingFee;
    private BigDecimal discountAmount;
    private BigDecimal firstOrderDiscount = BigDecimal.ZERO;
    private BigDecimal totalAmount;
    private String paymentMethod;
    private String status;
    private String deliveryAddress;
    private boolean wheelSpun;
    private LocalDateTime createdAt;
    private List<OrderItem> items = new ArrayList<>();

    /** Creates an empty order. */
    public Order() {}

    /** @return unique order ID */
    public int getOrderId() { return orderId; }
    /** @param orderId unique order ID */
    public void setOrderId(int orderId) { this.orderId = orderId; }

    /** @return buyer's user ID */
    public int getUserId() { return userId; }
    /** @param userId buyer's user ID */
    public void setUserId(int userId) { this.userId = userId; }

    /** @return applied user coupon ID, or null */
    public Integer getUserCouponId() { return userCouponId; }
    /** @param userCouponId applied user coupon ID, or null */
    public void setUserCouponId(Integer userCouponId) { this.userCouponId = userCouponId; }

    /** @return order subtotal excluding VAT */
    public BigDecimal getSubtotalAmount() { return subtotalAmount; }
    /** @param subtotalAmount order subtotal excluding VAT */
    public void setSubtotalAmount(BigDecimal subtotalAmount) { this.subtotalAmount = subtotalAmount; }

    /** @return total VAT amount */
    public BigDecimal getVatAmount() { return vatAmount; }
    /** @param vatAmount total VAT amount */
    public void setVatAmount(BigDecimal vatAmount) { this.vatAmount = vatAmount; }

    /** @return shipping fee */
    public BigDecimal getShippingFee() { return shippingFee; }
    /** @param shippingFee shipping fee */
    public void setShippingFee(BigDecimal shippingFee) { this.shippingFee = shippingFee; }

    /** @return coupon discount amount */
    public BigDecimal getDiscountAmount() { return discountAmount; }
    /** @param discountAmount coupon discount amount */
    public void setDiscountAmount(BigDecimal discountAmount) { this.discountAmount = discountAmount; }

    /** @return first-order 5% discount amount */
    public BigDecimal getFirstOrderDiscount() { return firstOrderDiscount; }
    /** @param firstOrderDiscount first-order 5% discount amount */
    public void setFirstOrderDiscount(BigDecimal firstOrderDiscount) { this.firstOrderDiscount = firstOrderDiscount; }

    /** @return final payable grand total */
    public BigDecimal getTotalAmount() { return totalAmount; }
    /** @param totalAmount final payable grand total */
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }

    /** @return payment method (e.g. COD) */
    public String getPaymentMethod() { return paymentMethod; }
    /** @param paymentMethod payment method */
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }

    /** @return order status (e.g. DELIVERED) */
    public String getStatus() { return status; }
    /** @param status order status */
    public void setStatus(String status) { this.status = status; }

    /** @return delivery address */
    public String getDeliveryAddress() { return deliveryAddress; }
    /** @param deliveryAddress delivery address */
    public void setDeliveryAddress(String deliveryAddress) { this.deliveryAddress = deliveryAddress; }

    /** @return true if this order's coupon wheel spin has been used */
    public boolean isWheelSpun() { return wheelSpun; }
    /** @param wheelSpun true if this order's coupon wheel spin has been used */
    public void setWheelSpun(boolean wheelSpun) { this.wheelSpun = wheelSpun; }

    /** @return order creation timestamp */
    public LocalDateTime getCreatedAt() { return createdAt; }
    /** @param createdAt order creation timestamp */
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    /** @return list of purchased line items */
    public List<OrderItem> getItems() { return items; }
    /** @param items list of purchased line items */
    public void setItems(List<OrderItem> items) { this.items = items; }
}
