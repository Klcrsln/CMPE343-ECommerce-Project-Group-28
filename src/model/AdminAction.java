package model;

/**
 * A recorded administrative action that may be undone by the admin who made it.
 */
public class AdminAction {

    private final int actionId;
    private final int targetUserId;
    private final String targetUsername;
    private final String actionType;
    private final String oldStatus;
    private final String newStatus;
    private final String oldRole;
    private final String newRole;

    /**
     * Creates an admin action record.
     *
     * @param actionId action ID
     * @param targetUserId affected user's ID
     * @param targetUsername affected user's username
     * @param actionType action type label
     * @param oldStatus seller status before the action
     * @param newStatus seller status after the action
     * @param oldRole role before the action
     * @param newRole role after the action
     */
    public AdminAction(int actionId, int targetUserId, String targetUsername, String actionType,
                       String oldStatus, String newStatus, String oldRole, String newRole) {
        this.actionId = actionId;
        this.targetUserId = targetUserId;
        this.targetUsername = targetUsername;
        this.actionType = actionType;
        this.oldStatus = oldStatus;
        this.newStatus = newStatus;
        this.oldRole = oldRole;
        this.newRole = newRole;
    }

    /** @return action ID */
    public int getActionId() { return actionId; }

    /** @return affected user's ID */
    public int getTargetUserId() { return targetUserId; }

    /** @return affected user's username */
    public String getTargetUsername() { return targetUsername; }

    /** @return action type label */
    public String getActionType() { return actionType; }

    /** @return seller status before the action */
    public String getOldStatus() { return oldStatus; }

    /** @return seller status after the action */
    public String getNewStatus() { return newStatus; }

    /** @return role before the action */
    public String getOldRole() { return oldRole; }

    /** @return role after the action */
    public String getNewRole() { return newRole; }
}
