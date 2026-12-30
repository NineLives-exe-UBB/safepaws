package com.ninelives.safepaws.validation;

/**
 * The email rules, shared by register, the tag order and the boost, so an address that passes one
 * passes them all.
 */
public final class EmailRules {

    /**
     * Something@something.something. Empty passes, so a missing email only gets its "is required"
     * message, and an optional email can be left out.
     */
    public static final String PATTERN = "^$|^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$";

    public static final String MESSAGE = "Email must be a valid email address";
    public static final String REQUIRED_MESSAGE = "Email is required";

    public static final int MAX_LENGTH = 255;
    public static final String MAX_LENGTH_MESSAGE = "Email must be at most 255 characters";

    private EmailRules() {
    }
}
