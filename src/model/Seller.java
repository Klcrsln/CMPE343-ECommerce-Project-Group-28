package model;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Represents a seller who retains all customer shopping privileges.
 */
public class Seller extends Customer {

    /**
     * Creates an approved seller account.
     *
     * @param userId unique user ID
     * @param username account username
     * @param passwordHash BCrypt password hash
     * @param name first name
     * @param surname surname
     * @param email email address
     * @param createdAt account creation timestamp
     */
    public Seller(int userId, String username, String passwordHash,
                  String name, String surname, String email,
                  LocalDateTime createdAt) {

        super(userId, username, passwordHash, name, surname,
              email, Role.SELLER, SellerStatus.APPROVED, createdAt);
    }

    @Override
    public String getMenuTitle() {
        return "SELLER MENU";
    }

    @Override
    public List<String> getMenuOptions() {
        List<String> options = getBaseShoppingOptions();
        options.add("My Products (add / update / delete)");
        options.add("Sales of My Products");
        options.add("My Statistics");
        options.add("Account Settings");
        return options;
    }
}
