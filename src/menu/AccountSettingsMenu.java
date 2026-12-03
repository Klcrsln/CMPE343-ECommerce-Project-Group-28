package menu;

import model.ProfileChange;
import model.User;
import service.AccountSettingsService;
import util.InputHandler;

import java.sql.SQLException;

/**
 * Lets a customer or seller edit and undo the last profile change in the current session.
 */
final class AccountSettingsMenu {

    private static final AccountSettingsService accountSettingsService = new AccountSettingsService();
    private ProfileChange lastChange;

    /**
     * Displays the signed-in user's profile and its available actions.
     *
     * @param user signed-in customer or seller
     * @return the account to display in the role menu
     */
    User show(User user) {
        try {
            user = accountSettingsService.loadProfile(user);
            while (true) {
                System.out.println("\n=== ACCOUNT SETTINGS ===");
                System.out.printf("%s %s <%s>%n", user.getName(), user.getSurname(), user.getEmail());
                System.out.println("1. Edit profile");
                System.out.println("2. Undo last profile change");
                System.out.println("0. Back");

                switch (InputHandler.readInt("Choose an option: ")) {
                    case 1:
                        edit(user);
                        break;
                    case 2:
                        undo(user);
                        break;
                    case 0:
                        return user;
                    default:
                        System.out.println("Invalid choice. Please select 0, 1, or 2.");
                }
            }
        } catch (IllegalArgumentException | IllegalStateException e) {
            System.out.println(e.getMessage());
        } catch (SQLException e) {
            System.out.println("Could not update the profile because of a database error.");
        }
        return user;
    }

    /**
     * Saves an edit after confirmation and keeps it available for undo.
     */
    private void edit(User user) throws SQLException {
        System.out.println("Leave a field blank to keep its current value.");
        String name = InputHandler.readString("First name [" + user.getName() + "]: ");
        String surname = InputHandler.readString("Surname [" + user.getSurname() + "]: ");
        String email = InputHandler.readString("Email [" + user.getEmail() + "]: ");

        if (InputHandler.readYesNo("Save profile changes? (yes/no): ")) {
            ProfileChange change = accountSettingsService.updateProfile(user, name, surname, email);
            if (change != null) {
                lastChange = change;
                System.out.println("Profile updated.");
            } else {
                System.out.println("No profile changes to save.");
            }
        }
    }

    /**
     * Shows the previous values and restores them only after confirmation.
     */
    private void undo(User user) throws SQLException {
        if (lastChange == null) {
            System.out.println("There is no profile change to undo in this session.");
            return;
        }
        if (!lastChange.matches(user)) {
            lastChange = null;
            System.out.println("The profile has changed since this edit. Undo is unavailable.");
            return;
        }

        System.out.printf("Restore profile to %s %s <%s>.%n", lastChange.getPreviousName(),
                lastChange.getPreviousSurname(), lastChange.getPreviousEmail());
        if (InputHandler.readYesNo("Undo the last profile change? (yes/no): ")) {
            accountSettingsService.undoProfile(user, lastChange);
            lastChange = null;
            System.out.println("Profile change undone.");
        } else {
            System.out.println("Undo cancelled.");
        }
    }
}
