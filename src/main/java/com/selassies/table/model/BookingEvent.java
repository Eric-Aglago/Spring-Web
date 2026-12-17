package com.selassies.table.model;

import java.time.Instant;

/**
 * One entry in a booking's append-only history.
 *
 * @param type what happened
 * @param at   when it happened
 */
public record BookingEvent(BookingEventType type, Instant at) {
}
