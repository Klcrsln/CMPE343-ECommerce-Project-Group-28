package menu;

import model.CartItem;
import model.Coupon;
import model.Order;
import model.OrderItem;
import model.UserCoupon;
import service.CartService;
import service.CheckoutService;
import service.CouponService;
import util.InputHandler;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

public class CheckoutMenu {
    private static final CartService cartService = new CartService();
    private static final CouponService couponService = new CouponService();
    private static final CheckoutService checkoutService = new CheckoutService();

    public static void show(int userId) {
        System.out.println("\n=== CHECKOUT (CASH ON DELIVERY) ===");
        try {
            List<CartItem> items = cartService.getCartItems(userId);
            if (items.isEmpty()) {
                System.out.println("Your cart is empty. Nothing to checkout.");
                return;
            }

            BigDecimal subtotal = cartService.calculateSubtotal(items);
            BigDecimal totalVat = cartService.calculateTotalVat(items);
            BigDecimal subtotalPlusVat = subtotal.add(totalVat);
            BigDecimal shippingFee = cartService.calculateShippingFee(subtotal);

            Integer selectedUserCouponId = null;
            BigDecimal discountAmount = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

            List<UserCoupon> availableCoupons = couponService.getUserAvailableCoupons(userId);
            if (!availableCoupons.isEmpty()) {
                System.out.println("\nYour Available Coupons:");
                for (UserCoupon uc : availableCoupons) {
                    Coupon c = uc.getCouponDetails();
                    System.out.printf("Coupon ID: %d | Code: %s | Discount: %s %s | Min Subtotal: %.2f TL%n",
                            uc.getUserCouponId(),
                            c.getCode(),
                            c.getDiscountValue().stripTrailingZeros().toPlainString(),
                            "PERCENT".equalsIgnoreCase(c.getDiscountType()) ? "%" : "TL",
                            c.getMinOrderAmount() != null ? c.getMinOrderAmount() : BigDecimal.ZERO);
                }

                if (InputHandler.readYesNo("Do you want to apply a coupon? (yes/no): ")) {
                    int chosenId = InputHandler.readPositiveInt("Enter Coupon ID: ");
                    UserCoupon matched = null;
                    for (UserCoupon uc : availableCoupons) {
                        if (uc.getUserCouponId() == chosenId) {
                            matched = uc;
                            break;
                        }
                    }

                    if (matched == null) {
                        System.out.println("Invalid Coupon ID! Proceeding without coupon.");
                    } else {
                        try {
                            discountAmount = couponService.calculateDiscount(matched.getCouponDetails(), subtotal, subtotalPlusVat);
                            selectedUserCouponId = matched.getUserCouponId();
                            System.out.printf("Coupon applied! Discount: -%.2f TL%n", discountAmount);
                        } catch (Exception e) {
                            System.out.println("Coupon cannot be applied: " + e.getMessage());
                        }
                    }
                }
            }

            BigDecimal discountedTotal = subtotalPlusVat.subtract(discountAmount);
            if (discountedTotal.compareTo(BigDecimal.ZERO) < 0) {
                discountedTotal = BigDecimal.ZERO;
            }
            BigDecimal estimatedGrandTotal = discountedTotal.add(shippingFee).setScale(2, RoundingMode.HALF_UP);

            System.out.println("\n--- ORDER SUMMARY ---");
            System.out.printf("Subtotal       : %.2f TL%n", subtotal);
            System.out.printf("Total VAT      : %.2f TL%n", totalVat);
            System.out.printf("Coupon Discount: -%.2f TL%n", discountAmount);
            System.out.printf("Shipping Fee   : %.2f TL%n", shippingFee);
            System.out.printf("PAYABLE (COD)  : %.2f TL%n", estimatedGrandTotal);

            String address = InputHandler.readString("\nEnter delivery address: ");
            if (address == null || address.trim().isEmpty()) {
                System.out.println("Checkout cancelled: Delivery address cannot be empty. Returning to cart...");
                return;
            }

            if (!InputHandler.readYesNo("Confirm order with Cash on Delivery (COD)? (yes/no): ")) {
                System.out.println("Checkout cancelled. Returning to cart...");
                return;
            }

            Order completedOrder = checkoutService.processCheckout(userId, selectedUserCouponId, address.trim());
            printCodReceipt(completedOrder);

            boolean wheelAlreadyUsed = false;
            if (!wheelAlreadyUsed && InputHandler.readYesNo("\nYou earned 1 free Coupon Wheel spin! Spin now? (yes/no): ")) {
                wheelAlreadyUsed = true;
                try {
                    Coupon won = couponService.spinCouponWheel(userId, completedOrder.getOrderId());
                    if (won != null) {
                        System.out.printf("CONGRATULATIONS! You won coupon '%s' (%s %s)!%n",
                                won.getCode(),
                                won.getDiscountValue().stripTrailingZeros().toPlainString(),
                                "PERCENT".equalsIgnoreCase(won.getDiscountType()) ? "%" : "TL");
                    } else {
                        System.out.println("Better luck next time! No coupon won this time.");
                    }
                } catch (Exception e) {
                    System.out.println("Wheel spin error: " + e.getMessage());
                }
            }

        } catch (Exception e) {
            System.out.println("Checkout failed: " + e.getMessage() + " Returning to cart...");
        }
    }

    private static void printCodReceipt(Order order) {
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
        System.out.printf("Subtotal        : %.2f TL%n", order.getSubtotalAmount());
        System.out.printf("Total VAT       : %.2f TL%n", order.getVatAmount());
        System.out.printf("Coupon Discount : -%.2f TL%n", order.getDiscountAmount());
        System.out.printf("Shipping Fee    : %.2f TL%n", order.getShippingFee());
        System.out.printf("TOTAL TO PAY    : %.2f TL%n", order.getTotalAmount());
        System.out.println("=========================================");
    }
}
