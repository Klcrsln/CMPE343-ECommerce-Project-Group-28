package model;

import java.math.BigDecimal;

/**
 * A product listed for sale by a seller.
 */
public class Product {

    private final int productId;
    private final int sellerId;
    private final String sellerName;
    private final int categoryId;
    private final String categoryName;
    private final String name;
    private final BigDecimal price;
    private final String condition;
    private final BigDecimal ratingAvg;
    private final int ratingCount;
    private final BigDecimal vatRate;
    private final int stock;
    private final boolean active;

    /**
     * Creates a product row.
     *
     * @param productId product ID
     * @param sellerId owner seller's user ID
     * @param sellerName owner seller's full name
     * @param categoryId category ID
     * @param categoryName category name
     * @param name product name
     * @param price unit price excluding VAT
     * @param condition NEW or SECONDHAND
     * @param ratingAvg average rating (0-5)
     * @param ratingCount number of ratings
     * @param vatRate VAT percentage
     * @param stock units in stock
     * @param active false if the product was deleted by its seller
     */
    public Product(int productId, int sellerId, String sellerName, int categoryId, String categoryName,
                   String name, BigDecimal price, String condition, BigDecimal ratingAvg, int ratingCount,
                   BigDecimal vatRate, int stock, boolean active) {
        this.productId = productId;
        this.sellerId = sellerId;
        this.sellerName = sellerName;
        this.categoryId = categoryId;
        this.categoryName = categoryName;
        this.name = name;
        this.price = price;
        this.condition = condition;
        this.ratingAvg = ratingAvg;
        this.ratingCount = ratingCount;
        this.vatRate = vatRate;
        this.stock = stock;
        this.active = active;
    }

    /** @return product ID */
    public int getProductId() { return productId; }

    /** @return owner seller's user ID */
    public int getSellerId() { return sellerId; }

    /** @return owner seller's full name */
    public String getSellerName() { return sellerName; }

    /** @return category ID */
    public int getCategoryId() { return categoryId; }

    /** @return category name */
    public String getCategoryName() { return categoryName; }

    /** @return product name */
    public String getName() { return name; }

    /** @return unit price excluding VAT */
    public BigDecimal getPrice() { return price; }

    /** @return NEW or SECONDHAND */
    public String getCondition() { return condition; }

    /** @return average rating */
    public BigDecimal getRatingAvg() { return ratingAvg; }

    /** @return number of ratings */
    public int getRatingCount() { return ratingCount; }

    /** @return VAT percentage */
    public BigDecimal getVatRate() { return vatRate; }

    /** @return units in stock */
    public int getStock() { return stock; }

    /** @return true if the product is still listed */
    public boolean isActive() { return active; }
}
