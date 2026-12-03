package model;

import java.time.LocalDateTime;

public class Rating {
    private int ratingId;
    private int userId;
    private int productId;
    private int score;
    private String comment;
    private LocalDateTime createdAt;

    private String productName;
    private String username;

    public Rating() {}

    public Rating(int userId, int productId, int score, String comment) {
        this.userId = userId;
        this.productId = productId;
        this.score = score;
        this.comment = comment;
    }

    public int getRatingId() { return ratingId; }
    public void setRatingId(int ratingId) { this.ratingId = ratingId; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public int getProductId() { return productId; }
    public void setProductId(int productId) { this.productId = productId; }

    public int getScore() { return score; }
    public void setScore(int score) { this.score = score; }

    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
}
