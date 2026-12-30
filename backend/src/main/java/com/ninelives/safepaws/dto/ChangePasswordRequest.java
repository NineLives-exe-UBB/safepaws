package com.ninelives.safepaws.dto;

import com.ninelives.safepaws.validation.MaxUtf8Bytes;
import com.ninelives.safepaws.validation.PasswordRules;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * Body of PUT /users/me/password. The new password follows the same rules as at register.
 */
public record ChangePasswordRequest(

        @NotBlank(message = "Current password is required")
        String currentPassword,

        @NotBlank(message = "New password is required")
        @Pattern(regexp = PasswordRules.PATTERN, message = PasswordRules.PATTERN_MESSAGE)
        @MaxUtf8Bytes(value = PasswordRules.MAX_BYTES, message = PasswordRules.MAX_BYTES_MESSAGE)
        String newPassword
) {
    @Override
    public String toString() {
        // never log a password
        return "ChangePasswordRequest[redacted]";
    }
}
