package com.selassies.table.service;

import com.selassies.table.config.BookingProperties;
import com.selassies.table.dto.BookingRequest;
import com.selassies.table.dto.BookingResponse;
import com.selassies.table.exception.ConflictException;
import com.selassies.table.exception.IdempotencyKeyReuseException;
import com.selassies.table.exception.InvalidFieldException;
import com.selassies.table.exception.NotFoundException;
import com.selassies.table.model.Booking;
import com.selassies.table.model.BookingDetails;
import com.selassies.table.model.DiningTable;
import com.selassies.table.repository.BookingRepository;
import com.selassies.table.repository.DiningTableRepository;
import com.selassies.table.repository.IdempotencyKeyStore;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Business rules for bookings: retry safety, table capacity, opening hours and slot
 * conflicts. Creating and cancelling run one at a time, so a check and the write that
 * follows it can never be split by another request.
 */
@Service
public class BookingService {

    public static final int MAX_KEY_LENGTH = 64;
    static final String KEY_FIELD = "Idempotency-Key";

    private static final Logger log = LoggerFactory.getLogger(BookingService.class);

    private final BookingRepository bookings;
    private final DiningTableRepository tables;
    private final IdempotencyKeyStore keys;
    private final AvailabilityService availability;
    private final BookingMapper mapper;
    private final BookingProperties properties;
    private final Clock clock;
    private final Object writeLock = new Object();

    public BookingService(BookingRepository bookings, DiningTableRepository tables,
                          IdempotencyKeyStore keys, AvailabilityService availability,
                          BookingMapper mapper, BookingProperties properties, Clock clock) {
        this.bookings = bookings;
        this.tables = tables;
        this.keys = keys;
        this.availability = availability;
        this.mapper = mapper;
        this.properties = properties;
        this.clock = clock;
    }

    /**
     * Creates a booking, or returns the one an earlier request with the same key created.
     *
     * @throws InvalidFieldException         when the key is unusable or a rule is broken
     * @throws IdempotencyKeyReuseException  when the key was used for a different request
     * @throws NotFoundException             when the table does not exist
     * @throws ConflictException             when the table is already held for the sitting
     */
    public BookingResult create(String idempotencyKey, BookingRequest request) {
        requireUsableKey(idempotencyKey);
        BookingDetails details = mapper.toDetails(request);
        synchronized (writeLock) {
            Optional<IdempotencyKeyStore.Entry> previous = keys.find(idempotencyKey);
            if (previous.isPresent()) {
                return replay(previous.get(), details);
            }
            DiningTable table = requireTable(details.tableId());
            requireSeats(table, details.partySize());
            requireOpeningHours(details.time());
            requireFreeSitting(details);
            Booking saved = bookings.save(Booking.confirmed(details, clock.instant()));
            keys.save(idempotencyKey, new IdempotencyKeyStore.Entry(details, saved.getId()));
            log.info("Booking {} created for table {} on {} at {}", saved.getId(),
                    details.tableId(), details.date(), details.time());
            return new BookingResult(mapper.toResponse(saved), false);
        }
    }

    public BookingResponse get(Long id) {
        return mapper.toResponse(find(id));
    }

    /**
     * Lists bookings, optionally narrowed to one day and/or one table.
     */
    public List<BookingResponse> list(LocalDate date, Long tableId) {
        return bookings.findAll().stream()
                .filter(booking -> date == null || booking.getDetails().date().equals(date))
                .filter(booking -> tableId == null
                        || booking.getDetails().tableId().equals(tableId))
                .map(mapper::toResponse)
                .toList();
    }

    /**
     * Cancels a booking, keeping it and its history. Cancelling twice changes nothing.
     *
     * @throws NotFoundException when the booking does not exist
     */
    public BookingResponse cancel(Long id) {
        synchronized (writeLock) {
            Booking booking = find(id);
            if (!booking.isActive()) {
                return mapper.toResponse(booking);
            }
            Booking cancelled = bookings.save(booking.cancelled(clock.instant()));
            log.info("Booking {} cancelled", id);
            return mapper.toResponse(cancelled);
        }
    }

    private BookingResult replay(IdempotencyKeyStore.Entry previous, BookingDetails details) {
        if (!previous.request().equals(details)) {
            throw new IdempotencyKeyReuseException(
                    "This Idempotency-Key was already used for a different booking request");
        }
        log.info("Retried request answered with existing booking {}", previous.bookingId());
        return new BookingResult(mapper.toResponse(find(previous.bookingId())), true);
    }

    private void requireUsableKey(String key) {
        if (key == null || key.isBlank() || key.length() > MAX_KEY_LENGTH) {
            throw new InvalidFieldException(KEY_FIELD,
                    "must be 1 to " + MAX_KEY_LENGTH + " characters");
        }
    }

    private DiningTable requireTable(Long tableId) {
        return tables.findById(tableId)
                .orElseThrow(() -> new NotFoundException("Table " + tableId + " not found"));
    }

    private void requireSeats(DiningTable table, int partySize) {
        if (partySize > table.getSeats()) {
            throw new InvalidFieldException("partySize", "exceeds the " + table.getSeats()
                    + " seats at table " + table.getLabel());
        }
    }

    private void requireOpeningHours(LocalTime time) {
        if (time.isBefore(properties.firstSitting()) || time.isAfter(properties.lastSitting())) {
            throw new InvalidFieldException("time", "must be between "
                    + properties.firstSitting() + " and " + properties.lastSitting());
        }
    }

    private void requireFreeSitting(BookingDetails details) {
        Optional<LocalTime> clash = availability.findClash(details.tableId(), details.date(),
                details.time());
        if (clash.isPresent()) {
            LocalTime start = clash.get();
            throw new ConflictException("Table " + details.tableId() + " is already booked "
                    + start + "-" + availability.endOf(start) + " on " + details.date());
        }
    }

    private Booking find(Long id) {
        return bookings.findById(id)
                .orElseThrow(() -> new NotFoundException("Booking " + id + " not found"));
    }
}
