package service;

import dao.SellerApplicationDAO;
import dao.UserDAO;
import model.Role;
import model.SellerApplication;
import model.User;

import java.sql.SQLException;
import java.util.List;

/**
 * Handles customer seller applications and administrative reviews.
 */
public class SellerApplicationService {

    private final UserDAO userDAO = new UserDAO();
    private final SellerApplicationDAO applicationDAO = new SellerApplicationDAO();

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
     * Lists the applications a signed-in admin can review.
     *
     * @param admin authenticated administrator
     * @return the pending applications
     * @throws IllegalArgumentException if the signed-in user is not an admin
     * @throws SQLException if the applications cannot be read
     */
    public List<SellerApplication> listPending(User admin) throws SQLException {
        requireAdmin(admin);
        return applicationDAO.findPending(admin.getUserId());
    }

    /**
     * Approves or rejects a pending application selected by the administrator.
     *
     * @param admin authenticated administrator
     * @param application the selected application from the review list
     * @param approve true to approve or false to reject
     * @return true if the decision was saved
     * @throws IllegalArgumentException if the signed-in user is not an admin
     * @throws SQLException if the decision cannot be saved
     */
    public boolean review(User admin, SellerApplication application, boolean approve) throws SQLException {
        requireAdmin(admin);
        return applicationDAO.review(admin.getUserId(), application, approve);
    }

    /**
     * Lists approved sellers that an administrator may demote back to customer.
     *
     * @param admin authenticated administrator
     * @return approved sellers
     * @throws IllegalArgumentException if the signed-in user is not an admin
     * @throws SQLException if the sellers cannot be read
     */
    public List<SellerApplication> listApprovedSellers(User admin) throws SQLException {
        requireAdmin(admin);
        return applicationDAO.findApprovedSellers(admin.getUserId());
    }

    /**
     * Demotes an approved seller back to a normal customer account.
     *
     * @param admin authenticated administrator
     * @param seller selected seller from the approved list
     * @return true if the seller role was revoked
     * @throws IllegalArgumentException if the signed-in user is not an admin
     * @throws SQLException if the update cannot be saved
     */
    public boolean revokeSeller(User admin, SellerApplication seller) throws SQLException {
        requireAdmin(admin);
        return applicationDAO.revokeSeller(admin.getUserId(), seller);
    }

    /**
     * Rejects missing users and users outside the admin role.
     */
    private void requireAdmin(User user) {
        if (user == null || user.getRole() != Role.ADMIN) {
            throw new IllegalArgumentException("Only admins can review seller applications.");
        }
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
