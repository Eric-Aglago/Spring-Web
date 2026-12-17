package com.selassies.table.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * A reservation made through the retry-safe bookings feature. Instances are immutable:
 * a change of status produces a new instance with one more history event.
 */
public final class Booking {

    private final Long id;
    private final BookingDetails details;
    private final BookingStatus status;
    private final List<BookingEvent> history;

    public Booking(Long id, BookingDetails details, BookingStatus status,
                   List<BookingEvent> history) {
        this.id = id;
        this.details = details;
        this.status = status;
        this.history = List.copyOf(history);
    }

    /**
     * Creates a new confirmed booking that has not been stored yet.
     */
    public static Booking confirmed(BookingDetails details, Instant createdAt) {
        return new Booking(null, details, BookingStatus.CONFIRMED,
                List.of(new BookingEvent(BookingEventType.CREATED, createdAt)));
    }

    /**
     * Returns this booking with the given id, used when the repository assigns one.
     */
    public Booking withId(Long newId) {
        return new Booking(newId, details, status, history);
    }

    /**
     * Returns this booking cancelled, with the cancellation added to its history.
     */
    public Booking cancelled(Instant at) {
        List<BookingEvent> events = new ArrayList<>(history);
        events.add(new BookingEvent(BookingEventType.CANCELLED, at));
        return new Booking(id, details, BookingStatus.CANCELLED, events);
    }

    public boolean isActive() {
        return status == BookingStatus.CONFIRMED;
    }

    public Instant getCreatedAt() {
        return history.getFirst().at();
    }

    public Long getId() {
        return id;
    }

    public BookingDetails getDetails() {
        return details;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public List<BookingEvent> getHistory() {
        return history;
    }
}
