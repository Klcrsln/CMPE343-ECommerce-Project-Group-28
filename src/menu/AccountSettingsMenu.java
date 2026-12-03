package menu;

import model.User;
import service.AccountSettingsService;
import util.InputHandler;

import java.sql.SQLException;

/**
 * Lets signed-in customers and sellers edit their profile.
 */
final class AccountSettingsMenu {

    private static final AccountSettingsService accountSettingsService = new AccountSettingsService();

    private AccountSettingsMenu() {
    }

    /**
     * Displays and optionally updates the signed-in user's profile.
     *
     * @param user signed-in customer or seller
     * @return the account to display in the role menu
     */
    static User show(User user) {
        try {
            user = accountSettingsService.loadProfile(user);
            System.out.println("\n=== ACCOUNT SETTINGS ===");
            System.out.println("Leave a field blank to keep its current value.");
            String name = InputHandler.readString("First name [" + user.getName() + "]: ");
            String surname = InputHandler.readString("Surname [" + user.getSurname() + "]: ");
            String email = InputHandler.readString("Email [" + user.getEmail() + "]: ");

            if (InputHandler.readYesNo("Save profile changes? (yes/no): ")) {
                boolean saved = accountSettingsService.updateProfile(user, name, surname, email);
                System.out.println(saved ? "Profile updated." : "No profile changes to save.");
            }
        } catch (IllegalArgumentException | IllegalStateException e) {
            System.out.println(e.getMessage());
        } catch (SQLException e) {
            System.out.println("Could not update the profile because of a database error.");
        }
        return user;
    }
}
