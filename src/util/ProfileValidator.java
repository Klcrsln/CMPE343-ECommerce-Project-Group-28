package util;

import java.util.regex.Pattern;

/**
 * Validates profile fields for registration and account settings (supporting Turkish and Unicode letters).
 */
public final class ProfileValidator {

    private static final Pattern NAME_PATTERN = Pattern.compile("^\\p{L}[\\p{L} .'-]{0,79}$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[A-Za-z0-9.!#$%&'*+/=?^_`{|}~-]+@[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?(?:\\.[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?)+$");

    private ProfileValidator() {
    }

    /**
     * Checks that a first name contains valid letters (including Turkish characters) and fits in 80 characters.
     *
     * @param name first name supplied by the user
     * @throws IllegalArgumentException if the first name is invalid
     */
    public static void validateName(String name) {
        if (name == null || name.isBlank() || name.trim().length() > 80) {
            throw new IllegalArgumentException("First name is required and must be at most 80 characters.");
        }
        if (!NAME_PATTERN.matcher(name.trim()).matches()) {
            throw new IllegalArgumentException(
                    "First name must start with a letter and contain only letters, spaces, '.', ''' or '-'.");
        }
    }

    /**
     * Checks that a surname contains valid letters (including Turkish characters) and fits in 80 characters.
     *
     * @param surname surname supplied by the user
     * @throws IllegalArgumentException if the surname is invalid
     */
    public static void validateSurname(String surname) {
        if (surname == null || surname.isBlank() || surname.trim().length() > 80) {
            throw new IllegalArgumentException("Surname is required and must be at most 80 characters.");
        }
        if (!NAME_PATTERN.matcher(surname.trim()).matches()) {
            throw new IllegalArgumentException(
                    "Surname must start with a letter and contain only letters, spaces, '.', ''' or '-'.");
        }
    }

    /**
     * Checks an email address's format and length.
     *
     * @param email email address supplied by the user
     * @throws IllegalArgumentException if the email address is invalid
     */
    public static void validateEmail(String email) {
        if (email == null || email.trim().length() > 120
                || !EMAIL_PATTERN.matcher(email.trim()).matches()) {
            throw new IllegalArgumentException("Enter a valid email address (e.g. name@example.com, max 120 chars).");
        }
    }
}
