package menu;

import model.CartItem;
import service.CartService;
import service.CheckoutService;
import util.ConsoleUI;
import util.InputHandler;

import java.math.BigDecimal;
import java.util.List;

/**
 * Displays the user's shopping cart and handles quantity updates, item removal and checkout routing.
 */
public final class CartMenu {

    private static final CartService cartService = new CartService();
    private static final CheckoutService checkoutService = new CheckoutService();

    private CartMenu() {
    }

    /**
     * Runs the interactive shopping cart menu for the signed-in user.
     *
     * @param userId ID of the signed-in user
     */
    public static void show(int userId) {
        while (true) {
            ConsoleUI.title("SHOPPING CART");
            List<CartItem> items;
            try {
                items = cartService.getCartItems(userId);
            } catch (Exception e) {
                ConsoleUI.error("Database error while loading cart: " + e.getMessage());
                return;
            }

            if (items.isEmpty()) {
                System.out.println("Your cart is currently empty.");
                return;
            }

            String divider = "─".repeat(78);
            System.out.println(ConsoleUI.CYAN + divider + ConsoleUI.RESET);
            System.out.println(ConsoleUI.CYAN + ConsoleUI.BOLD
                    + ConsoleUI.fit("ID", 4) + " │ "
                    + ConsoleUI.fit("Product", 34) + " │ "
                    + ConsoleUI.fit("Qty", 5) + " │ "
                    + ConsoleUI.fit("Unit Price", 12) + " │ "
                    + "VAT"
                    + ConsoleUI.RESET);
            System.out.println(ConsoleUI.CYAN + divider + ConsoleUI.RESET);

            for (CartItem item : items) {
                String name = item.getProductName() + (item.isActive() ? "" : " [INACTIVE]");
                System.out.println(ConsoleUI.YELLOW + ConsoleUI.fit(String.valueOf(item.getProductId()), 4) + ConsoleUI.RESET + " │ "
                        + ConsoleUI.fit(name, 34) + " │ "
                        + ConsoleUI.fit(String.valueOf(item.getQuantity()), 5) + " │ "
                        + ConsoleUI.GREEN + ConsoleUI.fit(String.format("%.2f TL", item.getUnitPrice()), 12) + ConsoleUI.RESET + " │ "
                        + "%" + item.getVatRate().stripTrailingZeros().toPlainString());
            }
            System.out.println(ConsoleUI.CYAN + divider + ConsoleUI.RESET);

            try {
                BigDecimal subtotal = cartService.calculateSubtotal(items);
                BigDecimal vat = cartService.calculateTotalVat(items);
                boolean firstOrder = checkoutService.isFirstOrder(userId);
                checkoutService.quote(subtotal, vat, null, firstOrder).print();
                if (firstOrder) {
                    System.out.println(ConsoleUI.GREEN + "  (First order: 5% off and free shipping are already included.)" + ConsoleUI.RESET);
                }
            } catch (Exception e) {
                ConsoleUI.error("Could not calculate the total: " + e.getMessage());
            }
            System.out.println(ConsoleUI.CYAN + divider + ConsoleUI.RESET);
            System.out.println();

            ConsoleUI.menuOption(1, "Update Item Quantity");
            ConsoleUI.menuOption(2, "Remove Item from Cart");
            ConsoleUI.menuOption(3, "Proceed to Checkout (COD)");
            ConsoleUI.menuOption(0, "Back to Menu");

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
                            ConsoleUI.error("Quantity cannot be negative. Enter 0 to remove.");
                            break;
                        }
                        cartService.updateItemQuantity(userId, updateId, newQty);
                        ConsoleUI.success(newQty == 0 ? "Item removed from cart." : "Item quantity updated.");
                        break;
                    case 2:
                        int removeId = InputHandler.readInt("Enter Product ID to remove (0 to cancel): ");
                        if (removeId == 0) {
                            break;
                        }
                        cartService.removeFromCart(userId, removeId);
                        ConsoleUI.success("Item removed from cart.");
                        break;
                    case 3:
                        CheckoutMenu.show(userId);
                        break;
                    case 0:
                        return;
                    default:
                        ConsoleUI.error("Invalid option! Please enter 0, 1, 2, or 3.");
                }
            } catch (Exception e) {
                ConsoleUI.error("Operation failed: " + e.getMessage());
            }
        }
    }
}
