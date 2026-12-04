package menu;

import model.CartItem;
import service.CartService;
import util.InputHandler;

import java.math.BigDecimal;
import java.util.List;

public class CartMenu {
    private static final CartService cartService = new CartService();

    public static void show(int userId) {
        while (true) {
            System.out.println("\n=== SHOPPING CART ===");
            List<CartItem> items;
            try {
                items = cartService.getCartItems(userId);
            } catch (Exception e) {
                System.out.println("Database error while loading cart: " + e.getMessage());
                return;
            }

            if (items.isEmpty()) {
                System.out.println("Your cart is currently empty.");
                return;
            }

            for (CartItem item : items) {
                String availability = item.isActive() ? "" : " [INACTIVE - REMOVE BEFORE CHECKOUT]";
                System.out.printf("ID: %d | %s%s | Qty: %d | Unit Price: %.2f TL | VAT: %%%s%n",
                        item.getProductId(),
                        item.getProductName(),
                        availability,
                        item.getQuantity(),
                        item.getUnitPrice(),
                        item.getVatRate().stripTrailingZeros().toPlainString());
            }

            BigDecimal subtotal = cartService.calculateSubtotal(items);
            BigDecimal totalVat = cartService.calculateTotalVat(items);
            BigDecimal shipping = cartService.calculateShippingFee(subtotal);
            BigDecimal grandTotal = subtotal.add(totalVat).add(shipping);

            System.out.println("-----------------------------------------");
            System.out.printf("Subtotal : %.2f TL%n", subtotal);
            System.out.printf("Total VAT: %.2f TL%n", totalVat);
            System.out.printf("Shipping : %.2f TL%n", shipping);
            System.out.printf("TOTAL    : %.2f TL%n", grandTotal);
            System.out.println("-----------------------------------------");

            System.out.println("1. Update Item Quantity");
            System.out.println("2. Remove Item from Cart");
            System.out.println("3. Proceed to Checkout (COD)");
            System.out.println("0. Back to Main Menu");

            int choice = InputHandler.readInt("Select an option: ");

            try {
                switch (choice) {
                    case 1:
                        int updateId = InputHandler.readPositiveInt("Enter Product ID to update: ");
                        int newQty = InputHandler.readInt("Enter new quantity (0 to remove item): ");
                        if (newQty < 0) {
                            System.out.println("Invalid input: Quantity cannot be negative. Enter 0 to remove.");
                            break;
                        }
                        cartService.updateItemQuantity(userId, updateId, newQty);
                        if (newQty == 0) {
                            System.out.println("Item removed from cart.");
                        } else {
                            System.out.println("Item quantity updated successfully.");
                        }
                        break;
                    case 2:
                        int removeId = InputHandler.readPositiveInt("Enter Product ID to remove: ");
                        cartService.removeFromCart(userId, removeId);
                        System.out.println("Item removed from cart.");
                        break;
                    case 3:
                        CheckoutMenu.show(userId);
                        break;
                    case 0:
                        return;
                    default:
                        System.out.println("Invalid option! Please enter 0, 1, 2, or 3.");
                }
            } catch (Exception e) {
                System.out.println("Operation failed: " + e.getMessage());
            }
        }
    }
}
