package model;

import java.math.BigDecimal;

/**
 * The price breakdown of a cart: items, VAT, first-order discount, coupon discount and shipping.
 * The same quote is shown to the user and re-checked when the order is saved.
 */
public class PriceQuote {

    private final BigDecimal subtotal;
    private final BigDecimal vat;
    private final BigDecimal firstOrderDiscount;
    private final BigDecimal couponDiscount;
    private final BigDecimal shippingFee;
    private final BigDecimal total;

    /**
     * Creates a price breakdown.
     *
     * @param subtotal item prices excluding VAT
     * @param vat total VAT
     * @param firstOrderDiscount first-order discount amount
     * @param couponDiscount coupon discount amount
     * @param shippingFee shipping fee
     * @param total amount to pay
     */
    public PriceQuote(BigDecimal subtotal, BigDecimal vat, BigDecimal firstOrderDiscount,
                      BigDecimal couponDiscount, BigDecimal shippingFee, BigDecimal total) {
        this.subtotal = subtotal;
        this.vat = vat;
        this.firstOrderDiscount = firstOrderDiscount;
        this.couponDiscount = couponDiscount;
        this.shippingFee = shippingFee;
        this.total = total;
    }

    /** @return item prices excluding VAT */
    public BigDecimal getSubtotal() { return subtotal; }

    /** @return total VAT */
    public BigDecimal getVat() { return vat; }

    /** @return first-order discount amount */
    public BigDecimal getFirstOrderDiscount() { return firstOrderDiscount; }

    /** @return coupon discount amount */
    public BigDecimal getCouponDiscount() { return couponDiscount; }

    /** @return shipping fee */
    public BigDecimal getShippingFee() { return shippingFee; }

    /** @return amount to pay */
    public BigDecimal getTotal() { return total; }

    /** Prints the breakdown as an aligned summary. */
    public void print() {
        System.out.printf("Subtotal             : %10.2f TL%n", subtotal);
        System.out.printf("VAT                  : %10.2f TL%n", vat);
        if (firstOrderDiscount.signum() > 0) {
            System.out.printf("First order (-5%%)    : %10.2f TL%n", firstOrderDiscount.negate());
        }
        if (couponDiscount.signum() > 0) {
            System.out.printf("Coupon discount      : %10.2f TL%n", couponDiscount.negate());
        }
        System.out.printf("Shipping             : %10.2f TL%n", shippingFee);
        System.out.printf("TOTAL (COD)          : %10.2f TL%n", total);
    }
}
