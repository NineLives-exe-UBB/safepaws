package com.ninelives.safepaws.support;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

/**
 * Logs a user in for a test the way JwtAuthenticationFilter does: the principal is the user id.
 */
public final class SecurityTestSupport {

    private SecurityTestSupport() {
    }

    public static void logInAs(Long userId) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(userId, null, List.of()));
    }

    public static void logOut() {
        SecurityContextHolder.clearContext();
    }
}
