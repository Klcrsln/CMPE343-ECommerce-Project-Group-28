package model;

/**
 * Represents the available user roles in the system.
 */
public enum Role {
    /** Standard buyer account. */
    CUSTOMER,
    /** Approved marketplace seller with all customer privileges. */
    SELLER,
    /** System administrator with all customer privileges and management tools. */
    ADMIN
}