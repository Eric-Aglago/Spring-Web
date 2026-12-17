package com.selassies.table.model;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * What the diner asked for: the table, the sitting and who is coming.
 *
 * @param tableId   the table to reserve
 * @param date      the day of the sitting
 * @param time      the start of the sitting
 * @param partySize how many guests
 * @param guestName who the booking is for
 * @param phone     contact number, kept internal
 */
public record BookingDetails(
        Long tableId,
        LocalDate date,
        LocalTime time,
        int partySize,
        String guestName,
        String phone) {
}
