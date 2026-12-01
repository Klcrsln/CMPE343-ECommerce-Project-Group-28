package model;

import java.time.LocalDateTime;

/**
 * Represents an administrator in the system.
 */
public class Admin extends Customer {

    public Admin(int userId, String username, String passwordHash,
                 String name, String surname, String email,
                 LocalDateTime createdAt) {

        super(userId, username, passwordHash, name, surname,
              email, Role.ADMIN, SellerStatus.NONE, createdAt);
    }
}