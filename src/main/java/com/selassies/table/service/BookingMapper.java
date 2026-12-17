package com.selassies.table.service;

import com.selassies.table.dto.BookingEventResponse;
import com.selassies.table.dto.BookingRequest;
import com.selassies.table.dto.BookingResponse;
import com.selassies.table.model.Booking;
import com.selassies.table.model.BookingDetails;
import org.springframework.stereotype.Component;

/**
 * Converts between booking DTOs and the domain model, so entities never reach a controller.
 */
@Component
public class BookingMapper {

    /**
     * Converts a request into booking details, trimming the guest name.
     */
    public BookingDetails toDetails(BookingRequest request) {
        return new BookingDetails(request.tableId(), request.date(), request.time(),
                request.partySize(), request.guestName().strip(), request.phone());
    }

    /**
     * Converts a booking into its response, leaving out the phone number.
     */
    public BookingResponse toResponse(Booking booking) {
        BookingDetails details = booking.getDetails();
        return new BookingResponse(
                booking.getId(),
                details.tableId(),
                details.date(),
                details.time(),
                details.partySize(),
                details.guestName(),
                booking.getStatus().name(),
                booking.getCreatedAt(),
                booking.getHistory().stream()
                        .map(event -> new BookingEventResponse(event.type().name(), event.at()))
                        .toList());
    }
}
