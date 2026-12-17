package com.selassies.table.exception;

/**
 * Thrown when a field is well formed but breaks a business rule, such as a party too large
 * for the table. Maps to 400 with the field named, like Bean Validation errors.
 */
public class InvalidFieldException extends RuntimeException {

    private final String field;

    public InvalidFieldException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
