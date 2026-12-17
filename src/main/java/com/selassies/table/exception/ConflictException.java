package com.selassies.table.exception;

/**
 * Thrown when a valid request clashes with the current state, such as a table already
 * booked for the sitting. Maps to 409.
 */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
