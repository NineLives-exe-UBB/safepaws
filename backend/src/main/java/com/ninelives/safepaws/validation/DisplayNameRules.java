package com.ninelives.safepaws.validation;

/**
 * The display name rules, shared by register and the profile so they cannot drift apart.
 */
public final class DisplayNameRules {

    public static final int MIN_LENGTH = 2;
    public static final int MAX_LENGTH = 50;

    public static final String REQUIRED_MESSAGE = "Display name is required";
    public static final String LENGTH_MESSAGE = "Display name must be between 2 and 50 characters";

    private DisplayNameRules() {
    }

    /**
     * Trimmed; blank becomes null, so a blank name only gets the "is required" message.
     */
    public static String normalize(String displayName) {
        return displayName == null || displayName.isBlank() ? null : displayName.strip();
    }
}
