package com.selassies.table.repository;

import com.selassies.table.model.Booking;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Repository;

/**
 * In-memory store of bookings. Bookings are never removed, so their history is kept.
 */
@Repository
public class BookingRepository {

    private final Map<Long, Booking> store = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong();

    public List<Booking> findAll() {
        return store.values().stream()
                .sorted(Comparator.comparing(Booking::getId))
                .toList();
    }

    public List<Booking> findByTableAndDate(Long tableId, LocalDate date) {
        return findAll().stream()
                .filter(booking -> booking.getDetails().tableId().equals(tableId))
                .filter(booking -> booking.getDetails().date().equals(date))
                .toList();
    }

    public Optional<Booking> findById(Long id) {
        return Optional.ofNullable(store.get(id));
    }

    /**
     * Stores the booking, assigning an id when it has none.
     */
    public Booking save(Booking booking) {
        Booking saved = booking.getId() != null
                ? booking
                : booking.withId(sequence.incrementAndGet());
        store.put(saved.getId(), saved);
        return saved;
    }
}
