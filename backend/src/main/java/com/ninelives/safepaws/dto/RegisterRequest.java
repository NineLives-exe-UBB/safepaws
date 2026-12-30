package com.ninelives.safepaws.dto;

import com.ninelives.safepaws.validation.DisplayNameRules;
import com.ninelives.safepaws.validation.EmailRules;
import com.ninelives.safepaws.validation.MaxUtf8Bytes;
import com.ninelives.safepaws.validation.PasswordRules;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Locale;

/**
 * Body of POST /auth/register. The email is trimmed and lowercased and the display name trimmed
 * before validation, so " Ana@SafePaws.dev " is checked and saved as "ana@safepaws.dev".
 */
public record RegisterRequest(

        @NotBlank(message = EmailRules.REQUIRED_MESSAGE)
        @Size(max = EmailRules.MAX_LENGTH, message = EmailRules.MAX_LENGTH_MESSAGE)
        @Email(regexp = EmailRules.PATTERN, message = EmailRules.MESSAGE)
        String email,

        @NotBlank(message = "Password is required")
        @Pattern(regexp = PasswordRules.PATTERN, message = PasswordRules.PATTERN_MESSAGE)
        @MaxUtf8Bytes(value = PasswordRules.MAX_BYTES, message = PasswordRules.MAX_BYTES_MESSAGE)
        String password,

        @NotBlank(message = DisplayNameRules.REQUIRED_MESSAGE)
        @Size(min = DisplayNameRules.MIN_LENGTH, max = DisplayNameRules.MAX_LENGTH,
                message = DisplayNameRules.LENGTH_MESSAGE)
        String displayName
) {
    public RegisterRequest {
        email = email == null ? null : email.strip().toLowerCase(Locale.ROOT);
        displayName = DisplayNameRules.normalize(displayName);
    }

    @Override
    public String toString() {
        // never log the password
        return "RegisterRequest[email=" + email + ", displayName=" + displayName + "]";
    }
}
