package model;

import util.ConsoleUI;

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

    /** Prints the breakdown as a website-style order summary card. */
    public void print() {
        int inner = 50;
        System.out.println("  " + ConsoleUI.MUTED + "┌─ " + ConsoleUI.CYAN + ConsoleUI.BOLD
                + "ORDER SUMMARY " + ConsoleUI.RESET + ConsoleUI.MUTED + "─".repeat(inner - 16) + "┐" + ConsoleUI.RESET);
        printLine("Items Subtotal (excl. VAT)", String.format("%.2f TL", subtotal), ConsoleUI.RESET, inner);
        printLine("Calculated VAT", String.format("%.2f TL", vat), ConsoleUI.RESET, inner);
        if (firstOrderDiscount.signum() > 0) {
            printLine("First-Order Gift (-5%)", String.format("-%.2f TL", firstOrderDiscount), ConsoleUI.GREEN, inner);
        }
        if (couponDiscount.signum() > 0) {
            printLine("Coupon Discount", String.format("-%.2f TL", couponDiscount), ConsoleUI.GREEN, inner);
        }
        String shipText = shippingFee.signum() == 0 ? "FREE" : String.format("%.2f TL", shippingFee);
        String shipColor = shippingFee.signum() == 0 ? ConsoleUI.GREEN + ConsoleUI.BOLD : ConsoleUI.RESET;
        printLine("Shipping & Handling", shipText, shipColor, inner);
        System.out.println("  " + ConsoleUI.MUTED + "├" + "─".repeat(inner) + "┤" + ConsoleUI.RESET);
        printLine(ConsoleUI.BOLD + "GRAND TOTAL (Cash on Delivery)" + ConsoleUI.RESET,
                String.format("%.2f TL", total), ConsoleUI.BRAND + ConsoleUI.BOLD, inner);
        System.out.println("  " + ConsoleUI.MUTED + "└" + "─".repeat(inner) + "┘" + ConsoleUI.RESET);
    }

    private static void printLine(String label, String value, String valueColor, int inner) {
        String row = ConsoleUI.splitRow("  " + label, valueColor + value + ConsoleUI.RESET + "  ", inner);
        System.out.println("  " + ConsoleUI.MUTED + "│" + ConsoleUI.RESET + row + ConsoleUI.MUTED + "│" + ConsoleUI.RESET);
    }
}
