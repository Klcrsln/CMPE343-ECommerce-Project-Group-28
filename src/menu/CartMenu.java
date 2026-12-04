package menu;

import model.CartItem;
import service.CartService;
import service.CheckoutService;
import util.ConsoleUI;
import util.InputHandler;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

/**
 * Displays the user's shopping bag, free-shipping progress meter, price summary and checkout actions.
 */
public final class CartMenu {

    private static final BigDecimal FREE_SHIPPING_TARGET = new BigDecimal("500.00");
    private static final CartService cartService = new CartService();
    private static final CheckoutService checkoutService = new CheckoutService();

    private CartMenu() {
    }

    /**
     * Runs the interactive shopping cart screen for the signed-in user.
     *
     * @param userId ID of the signed-in user
     */
    public static void show(int userId) {
        while (true) {
            ConsoleUI.page("Shopping Cart", "Home > Storefront > Shopping Cart");
            List<CartItem> items;
            try {
                items = cartService.getCartItems(userId);
            } catch (Exception e) {
                ConsoleUI.error("Database error while loading cart: " + e.getMessage());
                InputHandler.waitForEnter();
                return;
            }

            if (items.isEmpty()) {
                ConsoleUI.emptyState(
                        "Your shopping bag is currently empty.",
                        "Browse the Product Catalogue to add items — orders over 500 TL ship FREE!"
                );
                InputHandler.waitForEnter();
                return;
            }

            try {
                BigDecimal subtotal = cartService.calculateSubtotal(items);
                BigDecimal vat = cartService.calculateTotalVat(items);
                boolean firstOrder = checkoutService.isFirstOrder(userId);

                renderShippingBanner(subtotal, firstOrder);
                renderCartTable(items);
                System.out.println();
                checkoutService.quote(subtotal, vat, null, firstOrder).print();
            } catch (Exception e) {
                renderCartTable(items);
                ConsoleUI.error("Could not calculate order preview: " + e.getMessage());
            }

            ConsoleUI.menuGrid(
                    "SHOPPING BAG ACTIONS",
                    Arrays.asList(
                            "Update Item Quantity",
                            "Remove Item from Bag",
                            "Proceed to Checkout (Cash on Delivery)"
                    ),
                    "Back to Dashboard"
            );

            int choice = InputHandler.readInt("Select an option: ");

            try {
                switch (choice) {
                    case 1:
                        int updateId = InputHandler.readInt("Enter Product ID to update (0 to cancel): ");
                        if (updateId == 0) {
                            break;
                        }
                        int newQty = InputHandler.readInt("Enter new quantity (0 to remove item): ");
                        if (newQty < 0) {
                            ConsoleUI.error("Quantity cannot be negative. Enter 0 to remove the item.");
                            break;
                        }
                        cartService.updateItemQuantity(userId, updateId, newQty);
                        ConsoleUI.success(newQty == 0
                                ? "Item #" + updateId + " removed from your bag."
                                : "Updated Product #" + updateId + " quantity to " + newQty + ".");
                        break;
                    case 2:
                        int removeId = InputHandler.readInt("Enter Product ID to remove (0 to cancel): ");
                        if (removeId == 0) {
                            break;
                        }
                        cartService.removeFromCart(userId, removeId);
                        ConsoleUI.success("Item #" + removeId + " removed from your shopping bag.");
                        break;
                    case 3:
                        CheckoutMenu.show(userId);
                        break;
                    case 0:
                        return;
                    default:
                        ConsoleUI.error("Invalid option! Please enter 1, 2, 3, or 0.");
                }
            } catch (Exception e) {
                ConsoleUI.error("Operation failed: " + e.getMessage());
            }
        }
    }

    private static void renderShippingBanner(BigDecimal subtotal, boolean firstOrder) {
        int inner = ConsoleUI.PAGE_WIDTH - 2;
        String bar = ConsoleUI.progressBar(firstOrder ? FREE_SHIPPING_TARGET : subtotal, FREE_SHIPPING_TARGET, 24);
        String msg;
        if (firstOrder) {
            msg = ConsoleUI.GREEN + ConsoleUI.BOLD + "★ First-Order Welcome Perk Active: 5% OFF + FREE Shipping!" + ConsoleUI.RESET;
        } else if (subtotal.compareTo(FREE_SHIPPING_TARGET) >= 0) {
            msg = ConsoleUI.GREEN + ConsoleUI.BOLD + "✓ Congratulations! Your bag qualifies for FREE Shipping!" + ConsoleUI.RESET;
        } else {
            BigDecimal diff = FREE_SHIPPING_TARGET.subtract(subtotal);
            msg = String.format("Add %s%.2f TL%s more (excl. VAT) to unlock %sFREE Shipping%s!",
                    ConsoleUI.BRAND + ConsoleUI.BOLD, diff, ConsoleUI.RESET,
                    ConsoleUI.GREEN + ConsoleUI.BOLD, ConsoleUI.RESET);
        }

        System.out.println(ConsoleUI.MUTED + "┌" + "─".repeat(inner) + "┐" + ConsoleUI.RESET);
        System.out.println(ConsoleUI.MUTED + "│" + ConsoleUI.RESET
                + ConsoleUI.splitRow("  Shipping Meter: [" + bar + "]", msg + "  ", inner)
                + ConsoleUI.MUTED + "│" + ConsoleUI.RESET);
        System.out.println(ConsoleUI.MUTED + "└" + "─".repeat(inner) + "┘" + ConsoleUI.RESET);
    }

    private static void renderCartTable(List<CartItem> items) {
        int inner = ConsoleUI.PAGE_WIDTH - 2;
        System.out.println(ConsoleUI.MUTED + "┌" + "─".repeat(inner) + "┐" + ConsoleUI.RESET);
        String header = "  "
                + ConsoleUI.fit("ID", 6) + " │ "
                + ConsoleUI.fit("Product Name", 48) + " │ "
                + ConsoleUI.fit("Qty", 6) + " │ "
                + ConsoleUI.fitRight("Unit Price", 14) + " │ "
                + ConsoleUI.fit("VAT", 6) + " │ "
                + ConsoleUI.fitRight("Line Subtotal", 16);
        System.out.println(ConsoleUI.MUTED + "│" + ConsoleUI.RESET
                + ConsoleUI.CYAN + ConsoleUI.BOLD + ConsoleUI.fit(header, inner) + ConsoleUI.RESET
                + ConsoleUI.MUTED + "│" + ConsoleUI.RESET);
        System.out.println(ConsoleUI.MUTED + "├" + "─".repeat(inner) + "┤" + ConsoleUI.RESET);

        for (CartItem item : items) {
            String rawName = item.getProductName() + (item.isActive() ? "" : " [NO LONGER SOLD]");
            String nameCell = item.isActive()
                    ? ConsoleUI.BOLD + ConsoleUI.fit(rawName, 48) + ConsoleUI.RESET
                    : ConsoleUI.RED + ConsoleUI.BOLD + ConsoleUI.fit(rawName, 48) + ConsoleUI.RESET;
            BigDecimal lineSub = cartService.calculateLineSubtotal(item.getUnitPrice(), item.getQuantity());

            String row = "  "
                    + ConsoleUI.BRAND + ConsoleUI.BOLD + ConsoleUI.fit("#" + item.getProductId(), 6) + ConsoleUI.RESET
                    + ConsoleUI.MUTED + " │ " + ConsoleUI.RESET + nameCell
                    + ConsoleUI.MUTED + " │ " + ConsoleUI.RESET + ConsoleUI.fit("x" + item.getQuantity(), 6)
                    + ConsoleUI.MUTED + " │ " + ConsoleUI.RESET + ConsoleUI.fitRight(String.format("%.2f TL", item.getUnitPrice()), 14)
                    + ConsoleUI.MUTED + " │ " + ConsoleUI.RESET + ConsoleUI.MUTED
                    + ConsoleUI.fit("%" + item.getVatRate().stripTrailingZeros().toPlainString(), 6) + ConsoleUI.RESET
                    + ConsoleUI.MUTED + " │ " + ConsoleUI.RESET + ConsoleUI.GREEN + ConsoleUI.BOLD
                    + ConsoleUI.fitRight(String.format("%.2f TL", lineSub), 16) + ConsoleUI.RESET;
            System.out.println(ConsoleUI.MUTED + "│" + ConsoleUI.RESET
                    + ConsoleUI.fit(row, inner)
                    + ConsoleUI.MUTED + "│" + ConsoleUI.RESET);
        }
        System.out.println(ConsoleUI.MUTED + "└" + "─".repeat(inner) + "┘" + ConsoleUI.RESET);
    }
}
