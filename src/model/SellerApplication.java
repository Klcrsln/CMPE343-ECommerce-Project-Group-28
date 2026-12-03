package model;

/**
 * A pending seller application as it appeared when an admin opened the review list.
 */
public final class SellerApplication {

    private final int userId;
    private final String username;
    private final String fullName;
    private final int latestReviewId;

    /**
     * Creates a snapshot of a pending application, with zero for an application never reviewed.
     *
     * @param userId applicant's user ID
     * @param username applicant's username
     * @param fullName applicant's full name
     * @param latestReviewId ID of the last review, or zero if there is none
     */
    public SellerApplication(int userId, String username, String fullName, int latestReviewId) {
        this.userId = userId;
        this.username = username;
        this.fullName = fullName;
        this.latestReviewId = latestReviewId;
    }

    /** @return the applicant's user ID */
    public int getUserId() {
        return userId;
    }

    /** @return the applicant's username */
    public String getUsername() {
        return username;
    }

    /** @return the applicant's full name */
    public String getFullName() {
        return fullName;
    }

    /** @return the most recent decision ID, or zero if no decision exists */
    public int getLatestReviewId() {
        return latestReviewId;
    }
}
