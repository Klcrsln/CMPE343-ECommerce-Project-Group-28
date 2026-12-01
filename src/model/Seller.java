package model;

import java.time.LocalDateTime;

/**
 * Represents a seller with customer privileges.
 */
public class Seller extends Customer {

    public Seller(int userId, String username, String passwordHash,
                  String name, String surname, String email,
                  LocalDateTime createdAt) {

        super(userId, username, passwordHash, name, surname,
              email, Role.SELLER, SellerStatus.APPROVED, createdAt);
    }
}