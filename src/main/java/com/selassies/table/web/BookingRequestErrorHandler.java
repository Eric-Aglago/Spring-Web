package com.selassies.table.web;

import com.selassies.table.controller.BookingController;
import com.selassies.table.controller.TableAvailabilityController;
import com.selassies.table.web.GlobalExceptionHandler.ApiError;
import java.util.Map;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * Gives the new endpoints an {@link ApiError} body for malformed requests. It is limited to
 * the new controllers because the original endpoints answer these cases with an empty 400
 * body, and that published behaviour must not change. It uses the same shape and builder
 * as {@link GlobalExceptionHandler}.
 */
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(assignableTypes = {BookingController.class,
        TableAvailabilityController.class})
public class BookingRequestErrorHandler {

    /**
     * A required query parameter is missing: 400.
     */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiError> missingParameter(MissingServletRequestParameterException ex) {
        return GlobalExceptionHandler.build(HttpStatus.BAD_REQUEST,
                GlobalExceptionHandler.INVALID_REQUEST,
                Map.of(ex.getParameterName(), "is required"));
    }

    /**
     * A path or query value has the wrong type: 400.
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> typeMismatch(MethodArgumentTypeMismatchException ex) {
        return GlobalExceptionHandler.build(HttpStatus.BAD_REQUEST,
                GlobalExceptionHandler.INVALID_REQUEST,
                Map.of(ex.getName(), "has an invalid format"));
    }

    /**
     * The body is missing or not valid JSON: 400.
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> unreadable(HttpMessageNotReadableException ex) {
        return GlobalExceptionHandler.build(HttpStatus.BAD_REQUEST,
                "Request body is missing or is not valid JSON", Map.of());
    }
}
