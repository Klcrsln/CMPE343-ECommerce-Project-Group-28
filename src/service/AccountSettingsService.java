package service;

import dao.UserDAO;
import model.ProfileChange;
import model.User;
import util.PasswordUtil;
import util.ProfileValidator;

import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;

/**
 * Loads and edits the signed-in user's own profile.
 */
public class AccountSettingsService {

    private final UserDAO userDAO = new UserDAO();

    /**
     * Loads the signed-in user's current profile before editing.
     *
     * @param user signed-in user
     * @return current account as stored in the database
     * @throws IllegalArgumentException if the signed-in account is missing
     * @throws IllegalStateException if the account has been removed or its role has changed
     * @throws SQLException if the profile cannot be read
     */
    public User loadProfile(User user) throws SQLException {
        requireSignedInUser(user);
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
     * @return the saved change, or null if all values were already current
     * @throws IllegalArgumentException if the account is missing or any new field is invalid
     * @throws IllegalStateException if the displayed profile is out of date
     * @throws SQLException if the profile cannot be saved
     */
    public ProfileChange updateProfile(User current, String name, String surname, String email) throws SQLException {
        requireSignedInUser(current);
        String newName = updatedValue(name, current.getName());
        String newSurname = updatedValue(surname, current.getSurname());
        String newEmail = updatedValue(email, current.getEmail());

        boolean nameChanged = !newName.equals(current.getName());
        boolean surnameChanged = !newSurname.equals(current.getSurname());
        boolean emailChanged = !newEmail.equals(current.getEmail());
        if (!nameChanged && !surnameChanged && !emailChanged) {
            return null;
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

        ProfileChange change = new ProfileChange(current, newName, newSurname, newEmail);
        saveProfile(current, newName, newSurname, newEmail);
        return change;
    }

    /**
     * Restores the previous profile after the user confirms the undo.
     *
     * @param current signed-in account
     * @param change the edit selected for undo in this session
     * @throws IllegalArgumentException if the account is missing or the old email is already in use
     * @throws IllegalStateException if the account no longer matches the saved profile
     * @throws SQLException if the previous profile cannot be restored
     */
    public void undoProfile(User current, ProfileChange change) throws SQLException {
        requireSignedInUser(current);
        if (!change.matches(current)) {
            throw new IllegalStateException("The profile no longer matches the saved change.");
        }
        saveProfile(current, change.getPreviousName(), change.getPreviousSurname(), change.getPreviousEmail());
    }

    /**
     * Verifies the current password and saves a new BCrypt-hashed password for the signed-in user.
     *
     * @param current signed-in account
     * @param currentPassword plain-text current password
     * @param newPassword plain-text new password (4–72 UTF-8 bytes)
     * @throws IllegalArgumentException if current password is wrong or new password is invalid
     * @throws IllegalStateException if the account changed concurrently
     * @throws SQLException on database failure
     */
    public void changePassword(User current, String currentPassword, String newPassword) throws SQLException {
        requireSignedInUser(current);
        User fresh = userDAO.findById(current.getUserId());
        if (fresh == null) {
            throw new IllegalStateException("Your account could not be loaded.");
        }
        if (currentPassword == null || !PasswordUtil.verifyPassword(currentPassword, fresh.getPasswordHash())) {
            throw new IllegalArgumentException("Current password is incorrect.");
        }
        if (newPassword == null || newPassword.isBlank() || newPassword.length() < 4) {
            throw new IllegalArgumentException("New password must be at least 4 characters.");
        }
        if (newPassword.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("New password cannot exceed 72 UTF-8 bytes.");
        }
        String newHash = PasswordUtil.hashPassword(newPassword);
        if (!userDAO.updatePassword(fresh.getUserId(), fresh.getPasswordHash(), newHash)) {
            throw new IllegalStateException("Your password changed concurrently. Please try again.");
        }
        current.setPasswordHash(newHash);
    }

    /**
     * Saves profile fields and updates the session account only after the database accepts the change.
     */
    private void saveProfile(User current, String name, String surname, String email) throws SQLException {
        try {
            if (!userDAO.updateProfile(current, name, surname, email)) {
                throw new IllegalStateException("Your profile or role has changed. Reopen Account Settings.");
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new IllegalArgumentException("That email address is already in use.", e);
        }

        current.setName(name);
        current.setSurname(surname);
        current.setEmail(email);
    }

    /**
     * Keeps the stored value when the user leaves a field blank.
     */
    private String updatedValue(String input, String stored) {
        return input == null || input.isBlank() ? stored : input.trim();
    }

    /**
     * Requires a signed-in account before editing a profile.
     */
    private void requireSignedInUser(User user) {
        if (user == null) {
            throw new IllegalArgumentException("A signed-in user is required to edit profile settings.");
        }
    }
}
