package com.selassies.table.dto;

import java.time.Instant;

/**
 * One history entry of a booking, as returned to clients.
 *
 * @param type what happened, for example CREATED or CANCELLED
 * @param at   when it happened
 */
public record BookingEventResponse(String type, Instant at) {
}
