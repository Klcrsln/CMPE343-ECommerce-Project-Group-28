package menu;

import model.ProfileChange;
import model.User;
import service.AccountSettingsService;
import util.ConsoleUI;
import util.InputHandler;
import util.ProfileValidator;

import java.sql.SQLException;
import java.util.Arrays;

/**
 * Lets signed-in users view and edit their own profile card and undo the last profile change in the session.
 */
final class AccountSettingsMenu {

    private static final AccountSettingsService accountSettingsService = new AccountSettingsService();
    private ProfileChange lastChange;

    /**
     * Displays the signed-in user's profile card and its available actions.
     *
     * @param user signed-in user
     * @return updated user profile for the parent dashboard
     */
    User show(User user) {
        try {
            user = accountSettingsService.loadProfile(user);
            ConsoleUI.setCurrentUser(user);

            while (true) {
                ConsoleUI.page("Account Settings", "Home > Account Settings");
                renderProfileCard(user);

                String undoLabel = lastChange != null
                        ? "Undo Last Profile Change (Available)"
                        : "Undo Last Profile Change";
                ConsoleUI.menuGrid(
                        "PROFILE ACTIONS",
                        Arrays.asList("Edit Profile Information", undoLabel, "Change Password"),
                        "Back to Dashboard"
                );

                switch (InputHandler.readInt("Choose an option: ")) {
                    case 1:
                        edit(user);
                        ConsoleUI.setCurrentUser(user);
                        break;
                    case 2:
                        undo(user);
                        ConsoleUI.setCurrentUser(user);
                        break;
                    case 3:
                        changePassword(user);
                        break;
                    case 0:
                        return user;
                    default:
                        ConsoleUI.error("Invalid choice. Please select 1, 2, 3, or 0.");
                }
            }
        } catch (IllegalArgumentException | IllegalStateException e) {
            ConsoleUI.error(e.getMessage());
            InputHandler.waitForEnter();
        } catch (SQLException e) {
            ConsoleUI.error("Could not update the profile due to a database error.");
            InputHandler.waitForEnter();
        }
        return user;
    }

    private void renderProfileCard(User user) {
        int inner = ConsoleUI.PAGE_WIDTH - 2;
        System.out.println(ConsoleUI.MUTED + "┌─ " + ConsoleUI.CYAN + ConsoleUI.BOLD + "MY PROFILE CARD "
                + ConsoleUI.RESET + ConsoleUI.MUTED + "─".repeat(inner - 18) + "┐" + ConsoleUI.RESET);
        printField("Username", "@" + user.getUsername(), inner);
        printField("Full Name", ConsoleUI.BOLD + user.getFullName() + ConsoleUI.RESET, inner);
        printField("Email Address", ConsoleUI.BLUE + user.getEmail() + ConsoleUI.RESET, inner);
        printField("Account Role", ConsoleUI.roleBadge(user.getRole().name()), inner);
        String undoState = lastChange != null
                ? ConsoleUI.GREEN + "Yes — can restore to " + lastChange.getPreviousName() + " "
                + lastChange.getPreviousSurname() + " <" + lastChange.getPreviousEmail() + ">" + ConsoleUI.RESET
                : ConsoleUI.MUTED + "No profile edits made in this session" + ConsoleUI.RESET;
        printField("Session Undo", undoState, inner);
        System.out.println(ConsoleUI.MUTED + "└" + "─".repeat(inner) + "┘" + ConsoleUI.RESET);
    }

    private static void printField(String label, String value, int inner) {
        String row = "  " + ConsoleUI.MUTED + ConsoleUI.fit(label, 16) + ": " + ConsoleUI.RESET + value;
        System.out.println(ConsoleUI.MUTED + "│" + ConsoleUI.RESET
                + ConsoleUI.fit(row, inner)
                + ConsoleUI.MUTED + "│" + ConsoleUI.RESET);
    }

    private void edit(User user) throws SQLException {
        ConsoleUI.page("Edit Profile", "Home > Account Settings > Edit Profile");
        ConsoleUI.section("Edit Profile  (Leave any field blank to keep current value)");
        String name = readOptionalValid("First Name [" + user.getName() + "]: ", 1);
        String surname = readOptionalValid("Surname    [" + user.getSurname() + "]: ", 2);
        String email = readOptionalValid("Email      [" + user.getEmail() + "]: ", 3);

        if (name.isEmpty() && surname.isEmpty() && email.isEmpty()) {
            ConsoleUI.info("No profile changes were entered.");
            return;
        }

        if (InputHandler.readYesNo("Save profile changes? (y/n): ")) {
            try {
                ProfileChange change = accountSettingsService.updateProfile(user, name, surname, email);
                if (change != null) {
                    lastChange = change;
                    ConsoleUI.success("Profile updated successfully!");
                } else {
                    ConsoleUI.info("No profile changes were entered.");
                }
            } catch (IllegalArgumentException e) {
                ConsoleUI.error(e.getMessage());
            }
        }
    }

    private static String readOptionalValid(String prompt, int kind) {
        while (true) {
            String value = InputHandler.readString(prompt);
            if (value.isEmpty()) {
                return "";
            }
            try {
                if (kind == 1) {
                    ProfileValidator.validateName(value);
                } else if (kind == 2) {
                    ProfileValidator.validateSurname(value);
                } else {
                    ProfileValidator.validateEmail(value);
                }
                return value;
            } catch (IllegalArgumentException e) {
                ConsoleUI.error(e.getMessage());
            }
        }
    }

    private void undo(User user) throws SQLException {
        if (lastChange == null) {
            ConsoleUI.error("There is no profile change to undo in this session.");
            return;
        }
        if (!lastChange.matches(user)) {
            lastChange = null;
            ConsoleUI.error("Your profile changed externally since this edit. Undo is unavailable.");
            return;
        }

        ConsoleUI.page("Undo Profile Change", "Home > Account Settings > Undo");
        ConsoleUI.section("Undo Profile Edit");
        System.out.printf("  Restore profile to: %s%s %s <%s>%s%n",
                ConsoleUI.BOLD, lastChange.getPreviousName(),
                lastChange.getPreviousSurname(), lastChange.getPreviousEmail(), ConsoleUI.RESET);
        if (InputHandler.readYesNo("Confirm restoring previous profile values? (y/n): ")) {
            try {
                accountSettingsService.undoProfile(user, lastChange);
                lastChange = null;
                ConsoleUI.success("Profile restored to previous values.");
            } catch (IllegalArgumentException | IllegalStateException e) {
                ConsoleUI.error(e.getMessage());
            }
        } else {
            ConsoleUI.info("Undo cancelled.");
        }
    }

    private void changePassword(User user) throws SQLException {
        ConsoleUI.page("Change Password", "Home > Account Settings > Change Password");
        ConsoleUI.section("Update Account Password  (Leave blank to cancel)");
        String currentPw = InputHandler.readString("Current Password: ");
        if (currentPw.isEmpty()) {
            return;
        }
        String newPw = InputHandler.readString("New Password (4–72 characters, blank to cancel): ");
        if (newPw.isEmpty()) {
            return;
        }
        String confirmPw = InputHandler.readString("Confirm New Password: ");
        if (!newPw.equals(confirmPw)) {
            ConsoleUI.error("New password and confirmation do not match.");
            return;
        }
        try {
            accountSettingsService.changePassword(user, currentPw, newPw);
            ConsoleUI.success("Your password has been updated successfully!");
        } catch (IllegalArgumentException | IllegalStateException e) {
            ConsoleUI.error(e.getMessage());
        }
    }
}
