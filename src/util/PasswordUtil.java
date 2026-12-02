package util;

import at.favre.lib.crypto.bcrypt.BCrypt;
import java.nio.charset.StandardCharsets;

/**
 * Handles password hashing and verification.
 */
public final class PasswordUtil {

    private static final int COST = 12;

    private PasswordUtil() {
    }

    /**
     * Hashes a password using BCrypt.
     *
     * @param password plain text password
     * @return hashed password
     */
    public static String hashPassword(String password) {

        if (!isValidPassword(password)) {
            throw new IllegalArgumentException(
                    "Password must not be blank or exceed 72 bytes.");
        }

        return BCrypt.withDefaults()
                .hashToString(COST, password.toCharArray());
    }

    /**
     * Checks if a password matches the stored hash.
     *
     * @param password plain text password
     * @param passwordHash stored password hash
     * @return true if the password matches
     */
    public static boolean verifyPassword(String password,
                                         String passwordHash) {

        if (!isValidPassword(password)
                || passwordHash == null
                || passwordHash.isBlank()) {
            return false;
        }

        try {
            return BCrypt.verifyer()
                    .verify(password.toCharArray(), passwordHash)
                    .verified;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static boolean isValidPassword(String password) {
        return password != null
                && !password.isBlank()
                && password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }
}