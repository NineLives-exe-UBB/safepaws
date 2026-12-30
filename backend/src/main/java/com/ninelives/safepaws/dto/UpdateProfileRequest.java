package com.ninelives.safepaws.dto;

import com.ninelives.safepaws.validation.DisplayNameRules;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Body of PUT /users/me. The display name is trimmed before it is checked.
 */
public record UpdateProfileRequest(

        @NotBlank(message = DisplayNameRules.REQUIRED_MESSAGE)
        @Size(min = DisplayNameRules.MIN_LENGTH, max = DisplayNameRules.MAX_LENGTH,
                message = DisplayNameRules.LENGTH_MESSAGE)
        String displayName
) {
    public UpdateProfileRequest {
        displayName = DisplayNameRules.normalize(displayName);
    }
}
