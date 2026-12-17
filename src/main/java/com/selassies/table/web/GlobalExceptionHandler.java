package com.selassies.table.web;

import com.selassies.table.exception.ConflictException;
import com.selassies.table.exception.IdempotencyKeyReuseException;
import com.selassies.table.exception.InvalidFieldException;
import com.selassies.table.exception.NotFoundException;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Turns every client error into the same {@link ApiError} shape, so callers parse one
 * format whatever went wrong. Errors that the original endpoints answered with an empty
 * 400 body are handled for the new endpoints only, in {@link BookingRequestErrorHandler},
 * so the original endpoints keep exactly their inherited responses.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    static final String INVALID_REQUEST = "Invalid request";

    /**
     * The error body returned for every 4xx response.
     *
     * @param timestamp when the error happened
     * @param status    the HTTP status code
     * @param error     the status reason phrase
     * @param message   what went wrong, in plain words
     * @param fields    for 400 responses, each offending field and what is wrong with it
     */
    @Schema(name = "ApiError", description = "The error body of every 4xx response")
    public record ApiError(Instant timestamp, int status, String error, String message,
            Map<String, String> fields) {
    }

    /**
     * Unknown table, reservation or booking: 404.
     */
    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ApiError> notFound(NotFoundException ex) {
        return build(HttpStatus.NOT_FOUND, ex.getMessage(), Map.of());
    }

    /**
     * The request clashes with current state: 409.
     */
    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<ApiError> conflict(ConflictException ex) {
        return build(HttpStatus.CONFLICT, ex.getMessage(), Map.of());
    }

    /**
     * An idempotency key was reused with a different body: 422.
     */
    @ExceptionHandler(IdempotencyKeyReuseException.class)
    public ResponseEntity<ApiError> keyReused(IdempotencyKeyReuseException ex) {
        return build(HttpStatus.UNPROCESSABLE_CONTENT, ex.getMessage(), Map.of());
    }

    /**
     * Bean Validation failed: 400 with each bad field.
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> invalid(MethodArgumentNotValidException ex) {
        Map<String, String> fields = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(error -> fields.put(error.getField(), error.getDefaultMessage()));
        return build(HttpStatus.BAD_REQUEST, INVALID_REQUEST, fields);
    }

    /**
     * A business rule on one field was broken: 400 with that field.
     */
    @ExceptionHandler(InvalidFieldException.class)
    public ResponseEntity<ApiError> invalidField(InvalidFieldException ex) {
        return build(HttpStatus.BAD_REQUEST, INVALID_REQUEST,
                Map.of(ex.getField(), ex.getMessage()));
    }

    /**
     * A required header is missing: 400.
     */
    @ExceptionHandler(MissingRequestHeaderException.class)
    public ResponseEntity<ApiError> missingHeader(MissingRequestHeaderException ex) {
        return build(HttpStatus.BAD_REQUEST, INVALID_REQUEST,
                Map.of(ex.getHeaderName(), "is required"));
    }

    /**
     * Builds an error response in the shared shape. Every handler in this package uses it.
     */
    static ResponseEntity<ApiError> build(HttpStatus status, String message,
            Map<String, String> fields) {
        log.info("Request rejected with {}: {}", status.value(), message);
        ApiError body = new ApiError(Instant.now(), status.value(), status.getReasonPhrase(),
                message, fields);
        return ResponseEntity.status(status).body(body);
    }
}
