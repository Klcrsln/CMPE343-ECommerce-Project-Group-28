package model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Represents a customer in the system.
 */
public class Customer extends User {

    /**
     * Creates a customer account.
     *
     * @param userId unique user ID
     * @param username account username
     * @param passwordHash BCrypt password hash
     * @param name first name
     * @param surname surname
     * @param email email address
     * @param sellerStatus seller application status
     * @param createdAt account creation timestamp
     */
    public Customer(int userId, String username, String passwordHash,
                    String name, String surname, String email,
                    SellerStatus sellerStatus, LocalDateTime createdAt) {

        this(userId, username, passwordHash, name, surname,
             email, Role.CUSTOMER, sellerStatus, createdAt);
    }

    /**
     * Creates an account for a role that inherits customer capabilities.
     *
     * @param userId unique user ID
     * @param username account username
     * @param passwordHash BCrypt password hash
     * @param name first name
     * @param surname last name
     * @param email email address
     * @param role assigned user role
     * @param sellerStatus seller application status
     * @param createdAt account creation timestamp
     */
    protected Customer(int userId, String username, String passwordHash,
                       String name, String surname, String email,
                       Role role, SellerStatus sellerStatus,
                       LocalDateTime createdAt) {

        super(userId, username, passwordHash, name, surname,
              email, role, sellerStatus, createdAt);
    }

    @Override
    public String getMenuTitle() {
        return "CUSTOMER MENU";
    }

    /**
     * Returns base shopping operations shared across roles.
     *
     * @return base customer menu options
     */
    protected List<String> getBaseShoppingOptions() {
        return new ArrayList<>(List.of("Shopping Cart / Checkout"));
    }

    @Override
    public List<String> getMenuOptions() {
        List<String> options = getBaseShoppingOptions();
        options.add("Seller Application");
        options.add("Account Settings");
        return options;
    }
}
