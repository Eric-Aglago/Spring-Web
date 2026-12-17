package com.selassies.table.exception;

/**
 * Thrown when a requested table, reservation or booking does not exist. Maps to 404.
 */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
