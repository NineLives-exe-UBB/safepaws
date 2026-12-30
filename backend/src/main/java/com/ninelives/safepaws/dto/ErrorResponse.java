package com.ninelives.safepaws.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * The body of every error answer. The field errors are empty when the error is not about one field.
 */
public record ErrorResponse(
        int status,
        String error,
        String message,
        List<FieldError> fieldErrors,
        LocalDateTime timestamp
) {
    public record FieldError(
            String field,
            String message
    ) {
    }
}
