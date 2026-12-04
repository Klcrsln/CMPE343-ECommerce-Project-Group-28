package menu;

import dao.AdminActionDAO;
import dao.ReportDAO;
import model.AdminAction;
import model.User;
import util.InputHandler;

import java.sql.SQLException;
import java.util.List;

/**
 * Displays user reports and administrative actions.
 */
final class ReportMenu {

    private static final ReportDAO reportDAO = new ReportDAO();
    private static final AdminActionDAO adminActionDAO = new AdminActionDAO();

    private ReportMenu() {
    }

    /** Lists users without allowing administrators to edit their personal information. */
    static void listUsers() {
        try {
            List<String[]> users = reportDAO.listUsers();
            System.out.println("\n========== ALL USERS ==========");
            String format = "%-4s | %-15s | %-24s | %-28s | %-9s | %-13s | %s%n";
            System.out.printf(format, "ID", "Username", "Full Name", "Email", "Role", "Seller Status", "Created");
            for (String[] user : users) {
                System.out.printf(format, (Object[]) user);
            }
            System.out.println("Total: " + users.size() + " user(s).");
        } catch (SQLException e) {
            System.out.println("Could not list users because of a database error.");
        }
    }

    /**
     * Shows the admin's last review and reverts it after confirmation if it is still current.
     *
     * @param admin the signed-in administrator
     */
    static void undoAdminAction(User admin) {
        try {
            AdminAction action = adminActionDAO.findLastUndoable(admin.getUserId());
            if (action == null) {
                System.out.println("You have no administrative action to undo.");
                return;
            }

            System.out.printf("%s for %s: %s/%s -> %s/%s%n", action.getActionType(), action.getTargetUsername(),
                    action.getOldRole(), action.getOldStatus(), action.getNewRole(), action.getNewStatus());
            if (!InputHandler.readYesNo("Undo this action? (yes/no): ")) {
                System.out.println("Undo cancelled.");
                return;
            }

            if (adminActionDAO.undo(admin.getUserId(), action)) {
                System.out.println("Action undone. The application is pending again.");
            } else {
                System.out.println("This review is no longer current and could not be undone.");
            }
        } catch (SQLException e) {
            System.out.println("Could not undo the review because of a database error.");
        }
    }
}
