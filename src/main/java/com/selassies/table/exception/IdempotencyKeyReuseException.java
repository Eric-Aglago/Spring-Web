package com.selassies.table.exception;

/**
 * Thrown when an idempotency key that was already used arrives with a different request
 * body. Maps to 422.
 */
public class IdempotencyKeyReuseException extends RuntimeException {

    public IdempotencyKeyReuseException(String message) {
        super(message);
    }
}
