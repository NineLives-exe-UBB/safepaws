package com.ninelives.safepaws.exception;

import org.springframework.http.HttpStatus;

/**
 * 404: what the request points to does not exist, or the user may not know that it exists.
 */
public class NotFoundException extends ApiException {

    public NotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, message);
    }
}
