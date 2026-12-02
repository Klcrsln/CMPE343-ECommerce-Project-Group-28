package model;

import java.math.BigDecimal;
import java.sql.Timestamp;

public class Product {

    private int productId;
    private int sellerId;
    private int categoryId;
    private String name;
    private BigDecimal price;
    private String productCondition;
    private BigDecimal ratingAvg;
    private int ratingCount;
    private BigDecimal vatRate;
    private int stock;
    private boolean active;
    private Timestamp createdAt;

    public Product(int productId, int sellerId, int categoryId,
               String name, BigDecimal price, String productCondition,
               BigDecimal ratingAvg, int ratingCount,
               BigDecimal vatRate, int stock, boolean active,
               Timestamp createdAt) {

    this.productId = productId;
    this.sellerId = sellerId;
    this.categoryId = categoryId;
    this.name = name;
    this.price = price;
    this.productCondition = productCondition;
    this.ratingAvg = ratingAvg;
    this.ratingCount = ratingCount;
    this.vatRate = vatRate;
    this.stock = stock;
    this.active = active;
    this.createdAt = createdAt;
}
public int getProductId() {
    return productId;
}

public int getSellerId() {
    return sellerId;
}

public int getCategoryId() {
    return categoryId;
}

public String getName() {
    return name;
}

public BigDecimal getPrice() {
    return price;
}

public String getProductCondition() {
    return productCondition;
}

public BigDecimal getRatingAvg() {
    return ratingAvg;
}

public int getRatingCount() {
    return ratingCount;
}

public BigDecimal getVatRate() {
    return vatRate;
}

public int getStock() {
    return stock;
}

public boolean isActive() {
    return active;
}

public Timestamp getCreatedAt() {
    return createdAt;
}
public void setProductId(int productId) {
    this.productId = productId;
}

public void setSellerId(int sellerId) {
    this.sellerId = sellerId;
}

public void setCategoryId(int categoryId) {
    this.categoryId = categoryId;
}

public void setName(String name) {
    this.name = name;
}

public void setPrice(BigDecimal price) {
    this.price = price;
}

public void setProductCondition(String productCondition) {
    this.productCondition = productCondition;
}

public void setRatingAvg(BigDecimal ratingAvg) {
    this.ratingAvg = ratingAvg;
}

public void setRatingCount(int ratingCount) {
    this.ratingCount = ratingCount;
}

public void setVatRate(BigDecimal vatRate) {
    this.vatRate = vatRate;
}

public void setStock(int stock) {
    this.stock = stock;
}

public void setActive(boolean active) {
    this.active = active;
}

public void setCreatedAt(Timestamp createdAt) {
    this.createdAt = createdAt;
}

}
