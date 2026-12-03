package service;

import dao.UserDAO;
import model.Role;
import model.User;
import util.ProfileValidator;

import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;

/**
 * Loads and edits the signed-in customer's or seller's own profile.
 */
public class AccountSettingsService {

    private final UserDAO userDAO = new UserDAO();

    /**
     * Loads the signed-in user's current profile before editing.
     *
     * @param user signed-in customer or seller
     * @return current account as stored in the database
     * @throws IllegalArgumentException if the current role cannot edit a profile
     * @throws IllegalStateException if the account has been removed or its role has changed
     * @throws SQLException if the profile cannot be read
     */
    public User loadProfile(User user) throws SQLException {
        requireEditableRole(user);
        User current = userDAO.findById(user.getUserId());
        if (current == null || current.getRole() != user.getRole()) {
            throw new IllegalStateException("Your account has changed. Log out and sign in again.");
        }
        return current;
    }

    /**
     * Saves new profile values and refreshes the in-memory account after the database update.
     *
     * @param current account details displayed for editing
     * @param name new first name, or blank to keep the current value
     * @param surname new surname, or blank to keep the current value
     * @param email new email address, or blank to keep the current value
     * @return true if the profile was changed
     * @throws IllegalArgumentException if the role or any new field is invalid
     * @throws IllegalStateException if the displayed profile is out of date
     * @throws SQLException if the profile cannot be saved
     */
    public boolean updateProfile(User current, String name, String surname, String email) throws SQLException {
        requireEditableRole(current);
        String newName = updatedValue(name, current.getName());
        String newSurname = updatedValue(surname, current.getSurname());
        String newEmail = updatedValue(email, current.getEmail());

        boolean nameChanged = !newName.equals(current.getName());
        boolean surnameChanged = !newSurname.equals(current.getSurname());
        boolean emailChanged = !newEmail.equals(current.getEmail());
        if (!nameChanged && !surnameChanged && !emailChanged) {
            return false;
        }
        if (nameChanged) {
            ProfileValidator.validateName(newName);
        }
        if (surnameChanged) {
            ProfileValidator.validateSurname(newSurname);
        }
        if (emailChanged) {
            ProfileValidator.validateEmail(newEmail);
        }

        try {
            if (!userDAO.updateProfile(current, newName, newSurname, newEmail)) {
                throw new IllegalStateException("Your profile or role has changed. Reopen Account Settings.");
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new IllegalArgumentException("That email address is already in use.", e);
        }

        current.setName(newName);
        current.setSurname(newSurname);
        current.setEmail(newEmail);
        return true;
    }

    /**
     * Keeps the stored value when the user leaves a field blank.
     */
    private String updatedValue(String input, String stored) {
        return input == null || input.isBlank() ? stored : input.trim();
    }

    /**
     * Limits profile editing to signed-in customers and sellers.
     */
    private void requireEditableRole(User user) {
        if (user == null || (user.getRole() != Role.CUSTOMER && user.getRole() != Role.SELLER)) {
            throw new IllegalArgumentException("Only customers and sellers can edit their profile.");
        }
    }
}
