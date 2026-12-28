package com.ninelives.safepaws.exception;

import org.springframework.http.HttpStatus;

/**
 * 403: the user is logged in, but this is not theirs to read or change.
 */
public class ForbiddenException extends ApiException {

    public ForbiddenException(String message) {
        super(HttpStatus.FORBIDDEN, message);
    }
}
