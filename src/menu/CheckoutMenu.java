package menu;

import model.CartItem;
import model.Coupon;
import model.Order;
import model.OrderItem;
import model.PriceQuote;
import model.UserCoupon;
import service.CartService;
import service.CheckoutService;
import service.CouponService;
import util.ConsoleUI;
import util.InputHandler;

import java.math.BigDecimal;
import java.util.List;

/**
 * Cash on Delivery checkout: optional coupon, price summary, order receipt and the earned wheel spin.
 */
public final class CheckoutMenu {

    private static final CartService cartService = new CartService();
    private static final CouponService couponService = new CouponService();
    private static final CheckoutService checkoutService = new CheckoutService();

    private CheckoutMenu() {
    }

    /**
     * Runs the checkout flow for the signed-in user's cart.
     *
     * @param userId signed-in user's ID
     */
    public static void show(int userId) {
        ConsoleUI.title("CHECKOUT (CASH ON DELIVERY)");
        try {
            List<CartItem> items = cartService.getCartItems(userId);
            if (items.isEmpty()) {
                System.out.println("Your cart is empty. Nothing to checkout.");
                return;
            }
            if (items.stream().anyMatch(item -> !item.isActive())) {
                ConsoleUI.error("Your cart contains products that are no longer sold. Remove them first.");
                return;
            }

            BigDecimal subtotal = cartService.calculateSubtotal(items);
            BigDecimal vat = cartService.calculateTotalVat(items);
            boolean firstOrder = checkoutService.isFirstOrder(userId);
            if (firstOrder) {
                ConsoleUI.success("First order gift: 5% off and free shipping!");
            }

            UserCoupon coupon = chooseCoupon(userId, subtotal, vat, firstOrder);
            PriceQuote quote = checkoutService.quote(subtotal, vat,
                    coupon == null ? null : coupon.getCouponDetails(), firstOrder);

            System.out.println("\n--- ORDER SUMMARY ---");
            quote.print();

            String address = InputHandler.readString("\nDelivery address (leave blank to cancel): ");
            if (address.isEmpty() || !InputHandler.readYesNo("Confirm order with Cash on Delivery? (yes/no): ")) {
                System.out.println("Checkout cancelled. Returning to cart...");
                return;
            }

            Order order = checkoutService.processCheckout(userId,
                    coupon == null ? null : coupon.getUserCouponId(), address, quote.getTotal());
            printReceipt(order);

            int spins = couponService.countAvailableSpins(userId);
            ConsoleUI.success("You earned +1 wheel spin! Spins available: " + spins);
            if (InputHandler.readYesNo("Spin the coupon wheel now? (yes/no): ")) {
                CouponMenu.spin(userId);
            } else {
                System.out.println("You can spin any time from the My Coupons menu.");
            }
        } catch (Exception e) {
            ConsoleUI.error("Checkout failed: " + e.getMessage());
        }
    }

    /**
     * Lets the user pick one of his or her coupons; returns null for no coupon.
     */
    private static UserCoupon chooseCoupon(int userId, BigDecimal subtotal, BigDecimal vat, boolean firstOrder)
            throws Exception {
        List<UserCoupon> coupons = couponService.getUserAvailableCoupons(userId);
        if (coupons.isEmpty()) {
            return null;
        }

        System.out.println("\nYour coupons:");
        for (UserCoupon uc : coupons) {
            Coupon c = uc.getCouponDetails();
            System.out.printf("  ID %d | %s | %s off | min subtotal %.2f TL%n",
                    uc.getUserCouponId(), c.getCode(), c.getDiscountLabel(), c.getMinOrderAmount());
        }

        while (true) {
            int id = InputHandler.readInt("Coupon ID to use (0 = no coupon): ");
            if (id == 0) {
                return null;
            }
            UserCoupon selected = coupons.stream().filter(uc -> uc.getUserCouponId() == id).findFirst().orElse(null);
            if (selected == null) {
                ConsoleUI.error("Choose an ID from the list.");
                continue;
            }
            try {
                checkoutService.quote(subtotal, vat, selected.getCouponDetails(), firstOrder);
                ConsoleUI.success("Coupon " + selected.getCouponDetails().getCode() + " applied.");
                return selected;
            } catch (IllegalStateException e) {
                ConsoleUI.error(e.getMessage());
            }
        }
    }

    private static void printReceipt(Order order) {
        System.out.println("\n=========================================");
        System.out.println("           COD ORDER RECEIPT             ");
        System.out.println("=========================================");
        System.out.println("Order ID        : #" + order.getOrderId());
        System.out.println("Payment Method  : " + order.getPaymentMethod());
        System.out.println("Status          : " + order.getStatus());
        System.out.println("Delivery Address: " + order.getDeliveryAddress());
        System.out.println("-----------------------------------------");
        for (OrderItem item : order.getItems()) {
            System.out.printf("%s x%d | %.2f TL (VAT %%%s) -> %.2f TL%n",
                    item.getProductNameSnapshot(),
                    item.getQuantity(),
                    item.getUnitPriceSnapshot(),
                    item.getVatRateSnapshot().stripTrailingZeros().toPlainString(),
                    item.getLineTotal());
        }
        System.out.println("-----------------------------------------");
        new PriceQuote(order.getSubtotalAmount(), order.getVatAmount(), order.getFirstOrderDiscount(),
                order.getDiscountAmount(), order.getShippingFee(), order.getTotalAmount()).print();
        System.out.println("=========================================");
    }
}
