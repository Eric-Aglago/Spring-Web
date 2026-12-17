package com.selassies.table.dto;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * The sittings still free at one table on one day.
 *
 * @param tableId        the table
 * @param date           the day
 * @param sittingMinutes how long each sitting holds the table
 * @param freeSittings   start times that can still be booked
 */
public record AvailabilityResponse(
        Long tableId,
        LocalDate date,
        long sittingMinutes,
        List<LocalTime> freeSittings) {
}
