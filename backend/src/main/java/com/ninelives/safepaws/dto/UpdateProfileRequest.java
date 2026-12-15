package com.ninelives.safepaws.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Body of PUT /api/users/me. The display name is trimmed before it is checked.
 */
public record UpdateProfileRequest(

        @NotBlank(message = "Display name is required")
        @Size(min = 2, max = 50, message = "Display name must be between 2 and 50 characters")
        String displayName
) {
    public UpdateProfileRequest {
        // blank becomes null, so it only gets "Display name is required"
        displayName = displayName == null || displayName.isBlank() ? null : displayName.strip();
    }
}
