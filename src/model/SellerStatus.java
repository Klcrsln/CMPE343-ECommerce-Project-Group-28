package model;

/**
 * Represents the status of a seller application.
 */
public enum SellerStatus {
    /** No active seller application. */
    NONE,
    /** Seller application is awaiting administrator review. */
    PENDING,
    /** Seller application has been approved. */
    APPROVED,
    /** Seller application was declined by an administrator. */
    REJECTED
}