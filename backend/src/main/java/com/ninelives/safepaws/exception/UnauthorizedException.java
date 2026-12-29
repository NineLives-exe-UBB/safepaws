package com.ninelives.safepaws.exception;

import org.springframework.http.HttpStatus;

/**
 * 401: no logged-in user, or the user behind a valid token no longer exists.
 */
public class UnauthorizedException extends ApiException {

    public static final String MESSAGE = "Authentication is required";

    public UnauthorizedException() {
        super(HttpStatus.UNAUTHORIZED, MESSAGE);
    }
}
