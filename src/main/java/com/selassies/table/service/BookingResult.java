package com.selassies.table.service;

import com.selassies.table.dto.BookingResponse;

/**
 * Outcome of a create request.
 *
 * @param booking  the booking, new or previously created
 * @param replayed true when the request was a retry and nothing new was created
 */
public record BookingResult(BookingResponse booking, boolean replayed) {
}
