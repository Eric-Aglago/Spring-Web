package com.selassies.table.service;

import com.selassies.table.config.BookingProperties;
import com.selassies.table.dto.AvailabilityResponse;
import com.selassies.table.exception.InvalidFieldException;
import com.selassies.table.exception.NotFoundException;
import com.selassies.table.model.Booking;
import com.selassies.table.model.Reservation;
import com.selassies.table.repository.BookingRepository;
import com.selassies.table.repository.DiningTableRepository;
import com.selassies.table.repository.ReservationRepository;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;

/**
 * Owns the sitting rules: opening hours, and which sittings hold a table. A table is held
 * by every confirmed booking and every reservation made through the original endpoints,
 * for one sitting length from its start.
 */
@Service
public class AvailabilityService {

    private final BookingRepository bookings;
    private final ReservationRepository reservations;
    private final DiningTableRepository tables;
    private final BookingProperties properties;

    public AvailabilityService(BookingRepository bookings, ReservationRepository reservations,
            DiningTableRepository tables, BookingProperties properties) {
        this.bookings = bookings;
        this.reservations = reservations;
        this.tables = tables;
        this.properties = properties;
    }

    /**
     * Lists the start times still free at a table on a day.
     *
     * @throws NotFoundException when the table does not exist
     */
    public AvailabilityResponse availability(Long tableId, LocalDate date) {
        if (!tables.existsById(tableId)) {
            throw new NotFoundException("Table " + tableId + " not found");
        }
        List<LocalTime> taken = heldSittings(tableId, date);
        List<LocalTime> free = new ArrayList<>();
        LocalTime start = properties.firstSitting();
        while (!start.isAfter(properties.lastSitting())) {
            LocalTime candidate = start;
            if (taken.stream().noneMatch(held -> overlaps(held, candidate))) {
                free.add(candidate);
            }
            start = start.plus(properties.slotInterval());
        }
        return new AvailabilityResponse(tableId, date,
                properties.sittingLength().toMinutes(), free);
    }

    /**
     * Finds a sitting that already holds the table at the requested time, if any.
     */
    Optional<LocalTime> findClash(Long tableId, LocalDate date, LocalTime time) {
        return heldSittings(tableId, date).stream()
                .filter(held -> overlaps(held, time))
                .findFirst();
    }

    /**
     * Checks that a sitting may start at the given time.
     *
     * @throws InvalidFieldException when the time is outside opening hours
     */
    void requireWithinOpeningHours(LocalTime time) {
        if (time.isBefore(properties.firstSitting()) || time.isAfter(properties.lastSitting())) {
            throw new InvalidFieldException("time", "must be between "
                    + properties.firstSitting() + " and " + properties.lastSitting());
        }
    }

    LocalTime endOf(LocalTime start) {
        return start.plus(properties.sittingLength());
    }

    private List<LocalTime> heldSittings(Long tableId, LocalDate date) {
        Stream<LocalTime> fromBookings = bookings.findByTableAndDate(tableId, date).stream()
                .filter(Booking::isActive)
                .map(booking -> booking.getDetails().time());
        Stream<LocalTime> fromReservations = reservations.findByDate(date).stream()
                .filter(reservation -> reservation.getTableId().equals(tableId))
                .map(Reservation::getTime);
        return Stream.concat(fromBookings, fromReservations).toList();
    }

    private boolean overlaps(LocalTime first, LocalTime second) {
        Duration gap = Duration.between(first, second).abs();
        return gap.compareTo(properties.sittingLength()) < 0;
    }
}
