package com.selassies.table.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * A booking as returned to clients. The guest's phone number is deliberately left out.
 */
public record BookingResponse(
        Long id,
        Long tableId,
        LocalDate date,
        LocalTime time,
        int partySize,
        String guestName,
        String status,
        Instant createdAt,
        List<BookingEventResponse> history) {
}
