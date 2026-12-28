package com.ninelives.safepaws.exception;

import org.springframework.http.HttpStatus;

/**
 * 401: no logged-in user, or the user behind a valid token no longer exists.
 */
public class UnauthorizedException extends ApiException {

    public UnauthorizedException() {
        super(HttpStatus.UNAUTHORIZED, "Authentication is required");
    }
}
