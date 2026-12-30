package com.ninelives.safepaws.exception;

import org.springframework.http.HttpStatus;

/**
 * 400 for a rule that is not about one field, e.g. boosting a resolved announcement.
 * For a field that breaks a rule, use {@link InvalidRequestException}.
 */
public class BadRequestException extends ApiException {

    public BadRequestException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }
}
