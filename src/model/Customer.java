package model;

import java.time.LocalDateTime;

/**
 * Represents a customer in the system.
 */
public class Customer extends User {

    public Customer(int userId, String username, String passwordHash,
                    String name, String surname, String email,
                    SellerStatus sellerStatus, LocalDateTime createdAt) {

        this(userId, username, passwordHash, name, surname,
             email, Role.CUSTOMER, sellerStatus, createdAt);
    }

    protected Customer(int userId, String username, String passwordHash,
                       String name, String surname, String email,
                       Role role, SellerStatus sellerStatus,
                       LocalDateTime createdAt) {

        super(userId, username, passwordHash, name, surname,
              email, role, sellerStatus, createdAt);
    }
}