package com.ninelives.safepaws.exception;

import com.ninelives.safepaws.dto.ErrorResponse;
import org.springframework.http.HttpStatus;

import java.util.List;

/**
 * One or more fields break a rule that only the service can check, e.g. a message recipient who
 * never wrote, or query parameters of GET /announcements that do not go together.
 * Returned as 400 "Some fields are invalid", like a validation error.
 */
public class InvalidRequestException extends ApiException {

    public static final String MESSAGE = "Some fields are invalid";

    private final List<ErrorResponse.FieldError> fieldErrors;

    public InvalidRequestException(List<ErrorResponse.FieldError> fieldErrors) {
        super(HttpStatus.BAD_REQUEST, MESSAGE);
        this.fieldErrors = List.copyOf(fieldErrors);
    }

    public InvalidRequestException(String field, String message) {
        this(List.of(new ErrorResponse.FieldError(field, message)));
    }

    @Override
    public List<ErrorResponse.FieldError> getFieldErrors() {
        return fieldErrors;
    }
}
