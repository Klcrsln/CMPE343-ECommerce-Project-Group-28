package model;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Represents an administrator with all customer shopping privileges and administrative controls.
 */
public class Admin extends Customer {

    /**
     * Creates an administrator account.
     *
     * @param userId unique user ID
     * @param username account username
     * @param passwordHash BCrypt password hash
     * @param name first name
     * @param surname surname
     * @param email email address
     * @param createdAt account creation timestamp
     */
    public Admin(int userId, String username, String passwordHash,
                 String name, String surname, String email,
                 LocalDateTime createdAt) {

        super(userId, username, passwordHash, name, surname,
              email, Role.ADMIN, SellerStatus.NONE, createdAt);
    }

    @Override
    public String getMenuTitle() {
        return "ADMIN MENU";
    }

    @Override
    public List<String> getMenuOptions() {
        List<String> options = getBaseShoppingOptions();
        options.add("Review Seller Applications");
        options.add("Revoke Seller Role");
        options.add("Undo My Last Admin Action");
        options.add("View All Users");
        options.add("View All Products");
        options.add("System Statistics");
        options.add("Account Settings");
        return options;
    }
}
