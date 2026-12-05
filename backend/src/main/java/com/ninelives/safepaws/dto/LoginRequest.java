package com.ninelives.safepaws.dto;

import java.util.Locale;

/**
 * Body of POST /auth/login. The email is trimmed and lowercased, like at register, because that
 * is how it is saved.
 */
public record LoginRequest(
        String email,
        String password
) {
    public LoginRequest {
        email = email == null ? null : email.strip().toLowerCase(Locale.ROOT);
    }

    @Override
    public String toString() {
        // never log the password
        return "LoginRequest[email=" + email + "]";
    }
}
