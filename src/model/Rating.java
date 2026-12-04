package model;

import java.time.LocalDateTime;

/**
 * Represents a customer's 1-5 star rating and optional comment on a purchased product.
 */
public class Rating {
    private int ratingId;
    private int userId;
    private int productId;
    private int score;
    private String comment;
    private LocalDateTime createdAt;

    private String productName;
    private String username;

    /** Creates an empty rating. */
    public Rating() {}

    /**
     * Creates a rating with user, product, score and optional comment.
     *
     * @param userId rater's user ID
     * @param productId rated product ID
     * @param score score from 1 to 5
     * @param comment optional text comment
     */
    public Rating(int userId, int productId, int score, String comment) {
        this.userId = userId;
        this.productId = productId;
        this.score = score;
        this.comment = comment;
    }

    /** @return rating ID */
    public int getRatingId() { return ratingId; }
    /** @param ratingId rating ID */
    public void setRatingId(int ratingId) { this.ratingId = ratingId; }

    /** @return rater's user ID */
    public int getUserId() { return userId; }
    /** @param userId rater's user ID */
    public void setUserId(int userId) { this.userId = userId; }

    /** @return rated product ID */
    public int getProductId() { return productId; }
    /** @param productId rated product ID */
    public void setProductId(int productId) { this.productId = productId; }

    /** @return score between 1 and 5 */
    public int getScore() { return score; }
    /** @param score score between 1 and 5 */
    public void setScore(int score) { this.score = score; }

    /** @return optional comment */
    public String getComment() { return comment; }
    /** @param comment optional comment */
    public void setComment(String comment) { this.comment = comment; }

    /** @return rating creation timestamp */
    public LocalDateTime getCreatedAt() { return createdAt; }
    /** @param createdAt rating creation timestamp */
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    /** @return rated product's name */
    public String getProductName() { return productName; }
    /** @param productName rated product's name */
    public void setProductName(String productName) { this.productName = productName; }

    /** @return rater's username */
    public String getUsername() { return username; }
    /** @param username rater's username */
    public void setUsername(String username) { this.username = username; }
}
