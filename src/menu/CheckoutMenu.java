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
import util.ConsoleAnimations;
import util.ConsoleUI;
import util.InputHandler;
import util.MonaLisaEasterEgg;

import java.math.BigDecimal;
import java.util.List;

/**
 * Guided Cash-on-Delivery checkout page: coupon voucher selection, live summary, animated processing,
 * official invoice receipt and earned Lucky Wheel spin prompt.
 */
public final class CheckoutMenu {

    private static final CartService cartService = new CartService();
    private static final CouponService couponService = new CouponService();
    private static final CheckoutService checkoutService = new CheckoutService();
    private static final UserCoupon CANCELLED_COUPON = new UserCoupon();

    private CheckoutMenu() {
    }

    /**
     * Runs the checkout flow for the signed-in user's shopping bag.
     *
     * @param userId signed-in user's ID
     */
    public static void show(int userId) {
        ConsoleUI.page("Secure Checkout", "Home > Storefront > Shopping Cart > Checkout");
        renderCheckoutSteps(1);

        try {
            List<CartItem> items = cartService.getCartItems(userId);
            if (items.isEmpty()) {
                ConsoleUI.emptyState("Your cart is empty.", "Add products before proceeding to checkout.");
                InputHandler.waitForEnter();
                return;
            }
            if (items.stream().anyMatch(item -> !item.isActive())) {
                ConsoleUI.error("Your cart contains products that are no longer sold. Please remove them first.");
                InputHandler.waitForEnter();
                return;
            }
            for (CartItem item : items) {
                if (item.getQuantity() > item.getAvailableStock()) {
                    ConsoleUI.error("Insufficient stock for \"" + item.getProductName()
                            + "\": in cart " + item.getQuantity() + ", available " + item.getAvailableStock()
                            + ". Please update quantity or remove it in your cart first.");
                    InputHandler.waitForEnter();
                    return;
                }
            }

            BigDecimal subtotal = cartService.calculateSubtotal(items);
            BigDecimal vat = cartService.calculateTotalVat(items);
            boolean firstOrder = checkoutService.isFirstOrder(userId);
            if (firstOrder) {
                ConsoleUI.banner(ConsoleUI.GREEN + ConsoleUI.BOLD
                        + "★ FIRST-ORDER WELCOME GIFT APPLIED: 5% OFF + FREE SHIPPING!" + ConsoleUI.RESET);
            }

            UserCoupon coupon = chooseCoupon(userId, subtotal, vat, firstOrder);
            if (coupon == CANCELLED_COUPON) {
                ConsoleUI.info("Checkout cancelled. Returning to your shopping bag.");
                return;
            }
            PriceQuote quote = checkoutService.quote(subtotal, vat,
                    coupon == null ? null : coupon.getCouponDetails(), firstOrder);

            ConsoleUI.page("Confirm & Place Order", "Home > Storefront > Shopping Cart > Checkout");
            renderCheckoutSteps(2);
            System.out.println();
            quote.print();
            System.out.println();

            String address;
            while (true) {
                address = InputHandler.readString("Delivery Address (leave blank to cancel): ")
                        .replaceAll("\\s+", " ").trim();
                if (address.isEmpty()) {
                    ConsoleUI.info("Checkout cancelled. Returning to your shopping bag.");
                    return;
                }
                if (address.length() <= 500) {
                    break;
                }
                ConsoleUI.error("Delivery address can be at most 500 characters.");
            }
            if (!InputHandler.readYesNo("Place order now with Cash on Delivery? (y/n): ")) {
                ConsoleUI.info("Checkout cancelled. Returning to your shopping bag.");
                return;
            }

            Order order = checkoutService.processCheckout(userId,
                    coupon == null ? null : coupon.getUserCouponId(), address, quote.getTotal());
            ConsoleAnimations.playOrderProcessing();

            ConsoleUI.page("Order Confirmed", "Home > Storefront > Order #" + order.getOrderId());
            renderCheckoutSteps(3);
            printReceipt(order);

            if (MonaLisaEasterEgg.triggerIfPurchased(order)) {
                System.out.println();
                ConsoleUI.banner(ConsoleUI.YELLOW + ConsoleUI.BOLD
                        + "★ MASTERPIECE UNLOCKED: Leonardo da Vinci's Mona Lisa Particle Study opened in a new window!"
                        + ConsoleUI.RESET);
            }

            int spins = couponService.countAvailableSpins(userId);
            System.out.println();
            ConsoleUI.banner(ConsoleUI.GREEN + ConsoleUI.BOLD
                    + "✦ REWARD UNLOCKED: +1 Lucky Wheel Spin!  (Available Spins: " + spins + ")" + ConsoleUI.RESET);

            if (InputHandler.readYesNo("Spin the Lucky Coupon Wheel right now? (y/n): ")) {
                CouponMenu.spin(userId);
            } else {
                ConsoleUI.info("Your spin is saved — visit 'My Coupons & Wheel' anytime!");
                InputHandler.waitForEnter("Press [Enter] to continue...");
            }
        } catch (Exception e) {
            ConsoleUI.error("Checkout failed: " + e.getMessage());
            InputHandler.waitForEnter();
        }
    }

    private static void renderCheckoutSteps(int activeStep) {
        String s1 = stepPill(1, "Coupon & Perks", activeStep);
        String s2 = stepPill(2, "Address & Review", activeStep);
        String s3 = stepPill(3, "Order Confirmed", activeStep);
        String bar = s1 + ConsoleUI.MUTED + "   ───▶   " + ConsoleUI.RESET
                + s2 + ConsoleUI.MUTED + "   ───▶   " + ConsoleUI.RESET + s3;
        ConsoleUI.banner(bar);
    }

    private static String stepPill(int num, String label, int activeStep) {
        if (num < activeStep) {
            return ConsoleUI.GREEN + ConsoleUI.BOLD + "[✓ " + label + "]" + ConsoleUI.RESET;
        }
        if (num == activeStep) {
            return ConsoleUI.BRAND + ConsoleUI.BOLD + "[● " + num + ". " + label + "]" + ConsoleUI.RESET;
        }
        return ConsoleUI.MUTED + "[  " + num + ". " + label + "]" + ConsoleUI.RESET;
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

        int inner = ConsoleUI.PAGE_WIDTH - 2;
        System.out.println();
        System.out.println(ConsoleUI.MUTED + "┌─ " + ConsoleUI.CYAN + ConsoleUI.BOLD + "YOUR AVAILABLE COUPONS "
                + ConsoleUI.RESET + ConsoleUI.MUTED + "─".repeat(inner - 25) + "┐" + ConsoleUI.RESET);
        for (UserCoupon uc : coupons) {
            Coupon c = uc.getCouponDetails();
            boolean eligible = subtotal.compareTo(c.getMinOrderAmount()) >= 0;
            String statusBadge = eligible
                    ? ConsoleUI.GREEN + "[ELIGIBLE]" + ConsoleUI.RESET
                    : ConsoleUI.RED + "[Min " + String.format("%.2f TL", c.getMinOrderAmount()) + "]" + ConsoleUI.RESET;
            String row = String.format("  %sID #%d%s  │  %s%-10s%s  │  %s%-10s OFF%s  │  Min Subtotal: %8.2f TL  │  %s",
                    ConsoleUI.BRAND + ConsoleUI.BOLD, uc.getUserCouponId(), ConsoleUI.RESET,
                    ConsoleUI.BOLD, c.getCode(), ConsoleUI.RESET,
                    ConsoleUI.GREEN + ConsoleUI.BOLD, c.getDiscountLabel(), ConsoleUI.RESET,
                    c.getMinOrderAmount(), statusBadge);
            System.out.println(ConsoleUI.MUTED + "│" + ConsoleUI.RESET
                    + ConsoleUI.fit(row, inner)
                    + ConsoleUI.MUTED + "│" + ConsoleUI.RESET);
        }
        System.out.println(ConsoleUI.MUTED + "└" + "─".repeat(inner) + "┘" + ConsoleUI.RESET);
        System.out.println();

        while (true) {
            String raw = InputHandler.readString("Coupon ID to apply (0 = continue without coupon, blank = cancel checkout): ");
            if (raw.isEmpty()) {
                return CANCELLED_COUPON;
            }
            if (!InputHandler.isStrictInt(raw)) {
                ConsoleUI.error("Please enter a valid Coupon ID, 0 to skip, or leave blank to cancel.");
                continue;
            }
            int id;
            try {
                id = Integer.parseInt(raw);
            } catch (NumberFormatException ex) {
                ConsoleUI.error("Coupon ID is out of range.");
                continue;
            }
            if (id == 0) {
                return null;
            }
            UserCoupon selected = coupons.stream().filter(uc -> uc.getUserCouponId() == id).findFirst().orElse(null);
            if (selected == null) {
                ConsoleUI.error("Please choose a Coupon ID from the list above (or 0 to skip).");
                continue;
            }
            try {
                checkoutService.quote(subtotal, vat, selected.getCouponDetails(), firstOrder);
                ConsoleUI.success("Applied coupon " + selected.getCouponDetails().getCode() + "!");
                return selected;
            } catch (IllegalStateException e) {
                ConsoleUI.error(e.getMessage());
            }
        }
    }

    private static void printReceipt(Order order) {
        int inner = ConsoleUI.PAGE_WIDTH - 2;
        System.out.println();
        System.out.println(ConsoleUI.GREEN + "╔" + "═".repeat(inner) + "╗" + ConsoleUI.RESET);
        System.out.println(ConsoleUI.GREEN + "║" + ConsoleUI.RESET
                + ConsoleUI.center(ConsoleUI.GREEN + ConsoleUI.BOLD
                + "✓  OFFICIAL ORDER RECEIPT  —  HEPSITREND MARKETPLACE" + ConsoleUI.RESET, inner)
                + ConsoleUI.GREEN + "║" + ConsoleUI.RESET);
        System.out.println(ConsoleUI.GREEN + "╠" + "─".repeat(inner) + "╣" + ConsoleUI.RESET);

        String metaRow1 = ConsoleUI.splitRow(
                "  Order Number : " + ConsoleUI.BRAND + ConsoleUI.BOLD + "#" + order.getOrderId() + ConsoleUI.RESET,
                "Payment : " + ConsoleUI.BOLD + order.getPaymentMethod() + " (Cash on Delivery)  " + ConsoleUI.RESET,
                inner);
        String metaRow2 = ConsoleUI.splitRow(
                "  Ship To      : " + order.getDeliveryAddress(),
                "Status  : " + ConsoleUI.GREEN + ConsoleUI.BOLD + "[" + order.getStatus() + "]  " + ConsoleUI.RESET,
                inner);
        System.out.println(ConsoleUI.GREEN + "║" + ConsoleUI.RESET + metaRow1 + ConsoleUI.GREEN + "║" + ConsoleUI.RESET);
        System.out.println(ConsoleUI.GREEN + "║" + ConsoleUI.RESET + metaRow2 + ConsoleUI.GREEN + "║" + ConsoleUI.RESET);
        System.out.println(ConsoleUI.GREEN + "╠" + "─".repeat(inner) + "╣" + ConsoleUI.RESET);

        for (OrderItem item : order.getItems()) {
            String left = String.format("  • %-42s  x%-4d  @ %9.2f TL  (VAT %%%s)",
                    ConsoleUI.fit(item.getProductNameSnapshot(), 42),
                    item.getQuantity(),
                    item.getUnitPriceSnapshot(),
                    item.getVatRateSnapshot().stripTrailingZeros().toPlainString());
            String right = ConsoleUI.GREEN + ConsoleUI.BOLD
                    + String.format("%10.2f TL  ", item.getLineTotal()) + ConsoleUI.RESET;
            System.out.println(ConsoleUI.GREEN + "║" + ConsoleUI.RESET
                    + ConsoleUI.splitRow(left, right, inner)
                    + ConsoleUI.GREEN + "║" + ConsoleUI.RESET);
        }
        System.out.println(ConsoleUI.GREEN + "╚" + "═".repeat(inner) + "╝" + ConsoleUI.RESET);
        System.out.println();
        new PriceQuote(order.getSubtotalAmount(), order.getVatAmount(), order.getFirstOrderDiscount(),
                order.getDiscountAmount(), order.getShippingFee(), order.getTotalAmount()).print();
    }
}
