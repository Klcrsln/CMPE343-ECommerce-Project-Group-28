package model;

import java.math.BigDecimal;

/**
 * Represents a product line in a user's shopping cart along with live product pricing and stock metadata.
 */
public class CartItem {
    private int userId;
    private int productId;
    private int quantity;

    private String productName;
    private BigDecimal unitPrice;
    private BigDecimal vatRate;
    private int availableStock;
    private boolean active = true;

    /** Creates an empty cart item. */
    public CartItem() {}

    /**
     * Creates a cart item with owner, product and quantity.
     *
     * @param userId cart owner's user ID
     * @param productId product ID
     * @param quantity quantity in cart
     */
    public CartItem(int userId, int productId, int quantity) {
        this.userId = userId;
        this.productId = productId;
        this.quantity = quantity;
    }

    /** @return cart owner's user ID */
    public int getUserId() { return userId; }
    /** @param userId cart owner's user ID */
    public void setUserId(int userId) { this.userId = userId; }

    /** @return product ID */
    public int getProductId() { return productId; }
    /** @param productId product ID */
    public void setProductId(int productId) { this.productId = productId; }

    /** @return quantity in cart */
    public int getQuantity() { return quantity; }
    /** @param quantity quantity in cart */
    public void setQuantity(int quantity) { this.quantity = quantity; }

    /** @return product name */
    public String getProductName() { return productName; }
    /** @param productName product name */
    public void setProductName(String productName) { this.productName = productName; }

    /** @return unit price excluding VAT */
    public BigDecimal getUnitPrice() { return unitPrice; }
    /** @param unitPrice unit price excluding VAT */
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }

    /** @return VAT rate percentage */
    public BigDecimal getVatRate() { return vatRate; }
    /** @param vatRate VAT rate percentage */
    public void setVatRate(BigDecimal vatRate) { this.vatRate = vatRate; }

    /** @return available stock units */
    public int getAvailableStock() { return availableStock; }
    /** @param availableStock available stock units */
    public void setAvailableStock(int availableStock) { this.availableStock = availableStock; }

    /** @return true if the product is still active */
    public boolean isActive() { return active; }
    /** @param active true if the product is still active */
    public void setActive(boolean active) { this.active = active; }
}
