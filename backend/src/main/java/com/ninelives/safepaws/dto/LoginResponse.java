package com.ninelives.safepaws.dto;

import java.time.LocalDateTime;

/**
 * Answer of POST /auth/login: the JWT, when it expires and the logged-in user.
 */
public record LoginResponse(
        String token,
        LocalDateTime expiresAt,
        UserResponse user
) {
}
