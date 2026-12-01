package model;

import java.time.LocalDateTime;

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

    public int getUserId() {
        return userId;
    }

    public String getUsername() {
        return username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getName() {
        return name;
    }

    public String getSurname() {
        return surname;
    }

    public String getEmail() {
        return email;
    }

    public Role getRole() {
        return role;
    }

    public SellerStatus getSellerStatus() {
        return sellerStatus;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setSurname(String surname) {
        this.surname = surname;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public void setSellerStatus(SellerStatus sellerStatus) {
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
}
