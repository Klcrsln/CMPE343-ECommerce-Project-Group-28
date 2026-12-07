package model;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Base class for all users in the system.
 */
public abstract class User {

    private final int userId;
    private String username;
    private String passwordHash;
    private String name;
    private String surname;
    private String email;
    private final Role role;
    private SellerStatus sellerStatus;
    private final LocalDateTime createdAt;

    /**
     * Creates a user with the given information.
     *
     * @param userId unique user ID
     * @param username user's username
     * @param passwordHash hashed password
     * @param name user's first name
     * @param surname user's surname
     * @param email user's email address
     * @param role user's role
     * @param sellerStatus seller application status
     * @param createdAt account creation date
     */
    protected User(int userId, String username, String passwordHash,
                   String name, String surname, String email,
                   Role role, SellerStatus sellerStatus,
                   LocalDateTime createdAt) {

        validateRequiredField(username, "Username");
        validateRequiredField(passwordHash, "Password hash");
        validateRequiredField(name, "Name");
        validateRequiredField(surname, "Surname");
        validateRequiredField(email, "Email");

        validateRoleAndStatus(role, sellerStatus);

        this.userId = userId;
        this.username = username;
        this.passwordHash = passwordHash;
        this.name = name;
        this.surname = surname;
        this.email = email;
        this.role = role;
        this.sellerStatus = sellerStatus;
        this.createdAt = createdAt;
    }

    /**
     * Checks whether a required field is null or blank.
     */
    private static void validateRequiredField(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " cannot be empty.");
        }
    }

    /**
     * Checks whether the role and seller status are consistent.
     */
    private static void validateRoleAndStatus(Role role, SellerStatus status) {

        if (role == null || status == null) {
            throw new IllegalArgumentException(
                "Role and seller status cannot be null.");
        }

        if (role == Role.SELLER && status != SellerStatus.APPROVED) {
            throw new IllegalArgumentException(
                "Seller must have APPROVED status.");
        }

        if (role != Role.SELLER && status == SellerStatus.APPROVED) {
            throw new IllegalArgumentException(
                "Only sellers can have APPROVED status.");
        }

        if (role == Role.ADMIN && status != SellerStatus.NONE) {
            throw new IllegalArgumentException(
                "Admin must have NONE status.");
        }
    }

    /** @return unique user ID */
    public int getUserId() {
        return userId;
    }

    /** @return account username */
    public String getUsername() {
        return username;
    }

    /** @return BCrypt password hash */
    public String getPasswordHash() {
        return passwordHash;
    }

    /** @return user's first name */
    public String getName() {
        return name;
    }

    /** @return user's surname */
    public String getSurname() {
        return surname;
    }

    /** @return user's email address */
    public String getEmail() {
        return email;
    }

    /** @return user's role */
    public Role getRole() {
        return role;
    }

    /** @return current seller application status */
    public SellerStatus getSellerStatus() {
        return sellerStatus;
    }

    /** @return account creation timestamp */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /** @param username new non-blank username */
    public void setUsername(String username) {
        validateRequiredField(username, "Username");
        this.username = username;
    }

    /** @param passwordHash new non-blank BCrypt password hash */
    public void setPasswordHash(String passwordHash) {
        validateRequiredField(passwordHash, "Password hash");
        this.passwordHash = passwordHash;
    }

    /** @param name new non-blank first name */
    public void setName(String name) {
        validateRequiredField(name, "Name");
        this.name = name;
    }

    /** @param surname new non-blank surname */
    public void setSurname(String surname) {
        validateRequiredField(surname, "Surname");
        this.surname = surname;
    }

    /** @param email new non-blank email address */
    public void setEmail(String email) {
        validateRequiredField(email, "Email");
        this.email = email;
    }

    /** @param sellerStatus updated seller status consistent with the user's role */
    public void setSellerStatus(SellerStatus sellerStatus) {
        validateRoleAndStatus(this.role, sellerStatus);
        this.sellerStatus = sellerStatus;
    }

    /**
     * Returns the user's full name.
     *
     * @return first name and surname
     */
    public String getFullName() {
        return name + " " + surname;
    }

    /**
     * Returns the title displayed at the top of this user's main role menu.
     *
     * @return menu title
     */
    public abstract String getMenuTitle();

    /**
     * Returns the ordered list of menu options available to this user role.
     *
     * @return menu option labels
     */
    public abstract List<String> getMenuOptions();
}
