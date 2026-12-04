package model;

/**
 * Keeps the previous and saved profile values for one edit during a signed-in session.
 */
public final class ProfileChange {

    private final int userId;
    private final Role role;
    private final String previousName;
    private final String previousSurname;
    private final String previousEmail;
    private final String savedName;
    private final String savedSurname;
    private final String savedEmail;

    /**
     * Captures the profile before an edit and the values being saved.
     *
     * @param before account before the edit
     * @param savedName first name being saved
     * @param savedSurname surname being saved
     * @param savedEmail email address being saved
     */
    public ProfileChange(User before, String savedName, String savedSurname, String savedEmail) {
        this.userId = before.getUserId();
        this.role = before.getRole();
        this.previousName = before.getName();
        this.previousSurname = before.getSurname();
        this.previousEmail = before.getEmail();
        this.savedName = savedName;
        this.savedSurname = savedSurname;
        this.savedEmail = savedEmail;
    }

    /**
     * Checks that the current account still has the values written by this edit.
     *
     * @param current freshly loaded account
     * @return true if the account, role and saved profile fields match
     */
    public boolean matches(User current) {
        return current.getUserId() == userId
                && current.getRole() == role
                && current.getName().equals(savedName)
                && current.getSurname().equals(savedSurname)
                && current.getEmail().equals(savedEmail);
    }

    /** @return first name before the edit */
    public String getPreviousName() {
        return previousName;
    }

    /** @return surname before the edit */
    public String getPreviousSurname() {
        return previousSurname;
    }

    /** @return email address before the edit */
    public String getPreviousEmail() {
        return previousEmail;
    }
}
