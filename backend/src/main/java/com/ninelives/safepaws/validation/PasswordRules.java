package com.ninelives.safepaws.validation;

/**
 * The password rules of ADR 014, shared by register and password change so they cannot drift apart.
 */
public final class PasswordRules {

    /**
     * Blank passes, so an empty password only gets its "is required" message. At least 8 characters,
     * one uppercase letter, one digit and one special character (anything that is not a letter or a digit).
     */
    public static final String PATTERN = "^\\s*$|^(?=.*\\p{Lu})(?=.*\\p{Nd})(?=.*[^\\p{L}\\p{Nd}]).{8,}$";

    public static final String PATTERN_MESSAGE =
            "Password must have at least 8 characters, one uppercase letter, one digit and one special character";

    /**
     * BCrypt reads at most 72 bytes; a letter like "ă" takes 2.
     */
    public static final int MAX_BYTES = 72;

    public static final String MAX_BYTES_MESSAGE = "Password must be at most 72 characters";

    private PasswordRules() {
    }
}
