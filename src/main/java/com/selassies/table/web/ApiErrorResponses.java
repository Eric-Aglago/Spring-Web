package com.selassies.table.web;

/**
 * Descriptions shared by the OpenAPI annotations on the controllers.
 */
public final class ApiErrorResponses {

    public static final String BAD_REQUEST = "Invalid input; fields names each bad field";
    public static final String NOT_FOUND = "The table, reservation or booking does not exist";
    public static final String CONFLICT = "The table is already booked for that sitting";
    public static final String KEY_REUSED =
            "The Idempotency-Key was already used with a different request body";

    private ApiErrorResponses() {
    }
}
