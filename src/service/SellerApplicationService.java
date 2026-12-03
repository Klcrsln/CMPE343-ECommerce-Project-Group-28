package service;

import dao.UserDAO;
import model.Role;
import model.User;

import java.sql.SQLException;

/**
 * Handles seller applications for signed-in customers.
 */
public class SellerApplicationService {

    private final UserDAO userDAO = new UserDAO();

    /**
     * Loads the current customer account before displaying the application status.
     *
     * @param signedInUser authenticated customer
     * @return the current customer account
     * @throws IllegalArgumentException if the signed-in user is not a customer
     * @throws IllegalStateException if the account is no longer a customer
     * @throws SQLException if the account cannot be read
     */
    public User loadCustomer(User signedInUser) throws SQLException {
        requireCustomer(signedInUser);
        User customer = userDAO.findById(signedInUser.getUserId());
        if (customer == null || customer.getRole() != Role.CUSTOMER) {
            throw new IllegalStateException("Your account has changed. Log out and sign in again.");
        }
        return customer;
    }

    /**
     * Submits an application for the customer whose status was shown for confirmation.
     *
     * @param customer current customer account shown to the applicant
     * @return true if the application was submitted
     * @throws IllegalArgumentException if the user is not a customer
     * @throws SQLException if the application cannot be saved
     */
    public boolean submit(User customer) throws SQLException {
        requireCustomer(customer);
        return userDAO.submitSellerApplication(customer.getUserId(), customer.getSellerStatus());
    }

    /**
     * Rejects missing users and users outside the customer role.
     */
    private void requireCustomer(User user) {
        if (user == null || user.getRole() != Role.CUSTOMER) {
            throw new IllegalArgumentException("Only customers can apply to become sellers.");
        }
    }
}
