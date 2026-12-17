package com.selassies.table.repository;

import com.selassies.table.model.Reservation;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Repository;

/**
 * In-memory store of reservations made through the original {@code /api/reservations}
 * endpoints, seeded with two sample reservations.
 */
@Repository
public class ReservationRepository {

    private static final LocalDate SEED_DATE = LocalDate.of(2026, 12, 12);

    private final Map<Long, Reservation> store = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong();

    public ReservationRepository() {
        save(new Reservation(null, 2L, SEED_DATE, LocalTime.of(19, 0), 4,
                "Ama Owusu", "0244000111"));
        save(new Reservation(null, 1L, SEED_DATE, LocalTime.of(20, 0), 2,
                "Kofi Mensah", "0201234567"));
    }

    /**
     * Returns every reservation in id order.
     */
    public List<Reservation> findAll() {
        return store.values().stream()
                .sorted(Comparator.comparing(Reservation::getId))
                .toList();
    }

    /**
     * Returns the reservations on one day.
     */
    public List<Reservation> findByDate(LocalDate date) {
        return findAll().stream()
                .filter(reservation -> reservation.getDate().equals(date))
                .toList();
    }

    /**
     * Finds a reservation by id.
     */
    public Optional<Reservation> findById(Long id) {
        return Optional.ofNullable(store.get(id));
    }

    /**
     * Stores the reservation, assigning an id when it has none.
     */
    public Reservation save(Reservation reservation) {
        Long id = reservation.getId() != null
                ? reservation.getId()
                : sequence.incrementAndGet();
        Reservation saved = new Reservation(id, reservation.getTableId(),
                reservation.getDate(), reservation.getTime(), reservation.getPartySize(),
                reservation.getGuestName(), reservation.getPhone());
        store.put(id, saved);
        return saved;
    }

    /**
     * Removes a reservation if present.
     */
    public void deleteById(Long id) {
        store.remove(id);
    }
}
