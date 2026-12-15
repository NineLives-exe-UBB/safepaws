package com.ninelives.safepaws.dto;

import com.ninelives.safepaws.model.User;

import java.time.LocalDateTime;

/**
 * The logged-in user on the profile page: never the password or its hash.
 */
public record UserProfileResponse(
        Long id,
        String email,
        String displayName,
        LocalDateTime createdAt
) {
    public static UserProfileResponse from(User user) {
        return new UserProfileResponse(user.getId(), user.getEmail(), user.getDisplayName(),
                ApiTime.toSeconds(user.getCreatedAt()));
    }
}
