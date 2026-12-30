package com.ninelives.safepaws.exception;

import com.ninelives.safepaws.dto.ErrorResponse;
import org.springframework.http.HttpStatus;

import java.util.List;

/**
 * An error the client should see: the HTTP status of the answer and its message. Thrown on purpose
 * by the services; {@link GlobalExceptionHandler} turns every one into the standard error body.
 */
public class ApiException extends RuntimeException {

    private final HttpStatus status;

    public ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public ApiException(HttpStatus status, String message, Throwable cause) {
        super(message, cause);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }

    /**
     * The fields that broke a rule; empty for an error that is not about one field.
     */
    public List<ErrorResponse.FieldError> getFieldErrors() {
        return List.of();
    }
}
