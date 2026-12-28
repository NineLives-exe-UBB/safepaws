package com.ninelives.safepaws.exception;

import com.ninelives.safepaws.dto.ApiTime;
import com.ninelives.safepaws.dto.ErrorResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import tools.jackson.databind.exc.InvalidFormatException;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Turns every exception into the standard {@link ErrorResponse} body.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private static final String INVALID_FIELDS = "Some fields are invalid";

    /**
     * One or more fields broke a validation rule of the request DTO.
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
        List<ErrorResponse.FieldError> fieldErrors = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> new ErrorResponse.FieldError(error.getField(), error.getDefaultMessage()))
                .sorted(Comparator.comparing(ErrorResponse.FieldError::field))
                .toList();
        return build(HttpStatus.BAD_REQUEST, INVALID_FIELDS, fieldErrors);
    }

    /**
     * The body is not valid JSON, or a value has the wrong type (e.g. an unknown enum value or a bad date).
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadable(HttpMessageNotReadableException ex) {
        if (ex.getCause() instanceof InvalidFormatException invalid && !invalid.getPath().isEmpty()) {
            String field = invalid.getPath().getLast().getPropertyName();
            return build(HttpStatus.BAD_REQUEST, INVALID_FIELDS, List.of(new ErrorResponse.FieldError(
                    field, invalidValueMessage(invalid.getValue(), invalid.getTargetType()))));
        }
        return build(HttpStatus.BAD_REQUEST, "Malformed request body", List.of());
    }

    /**
     * Every error thrown on purpose: not found, forbidden, a broken rule, a failed payment, a wrong
     * login... With the fields that broke a rule, when there are any.
     */
    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ErrorResponse> handleApiException(ApiException ex) {
        return build(ex.getStatus(), ex.getMessage(), ex.getFieldErrors());
    }

    /**
     * A path or query parameter has the wrong type, e.g. {@code /announcements/abc} or {@code ?species=Cat}.
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return build(HttpStatus.BAD_REQUEST, INVALID_FIELDS, List.of(new ErrorResponse.FieldError(
                ex.getName(), invalidValueMessage(ex.getValue(), ex.getRequiredType()))));
    }

    /**
     * Everything else. Spring's own web exceptions (unknown URL, wrong HTTP method, wrong content type...)
     * carry their status; anything unexpected becomes a 500 without exposing internal details.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleOther(Exception ex) {
        if (ex instanceof org.springframework.web.ErrorResponse springError) {
            HttpStatusCode status = springError.getStatusCode();
            String detail = springError.getBody().getDetail();
            return build(status, detail != null ? detail : reasonPhrase(status), List.of());
        }
        log.error("Unexpected error", ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred", List.of());
    }

    /**
     * "Invalid value 'Cat'", and for an enum also the values it accepts: ", allowed values: CAT, DOG, OTHER".
     */
    private static String invalidValueMessage(Object value, Class<?> type) {
        String message = "Invalid value '" + value + "'";
        if (type != null && type.isEnum()) {
            message += ", allowed values: " + Arrays.stream(type.getEnumConstants())
                    .map(Object::toString)
                    .collect(Collectors.joining(", "));
        }
        return message;
    }

    private ResponseEntity<ErrorResponse> build(
            HttpStatusCode status, String message, List<ErrorResponse.FieldError> fieldErrors) {
        ErrorResponse body = new ErrorResponse(
                status.value(),
                reasonPhrase(status),
                message,
                fieldErrors,
                ApiTime.toSeconds(LocalDateTime.now())
        );
        return ResponseEntity.status(status).body(body);
    }

    private static String reasonPhrase(HttpStatusCode status) {
        HttpStatus known = HttpStatus.resolve(status.value());
        return known != null ? known.getReasonPhrase() : "Error";
    }
}
