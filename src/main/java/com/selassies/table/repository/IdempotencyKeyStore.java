package com.selassies.table.repository;

import com.selassies.table.model.BookingDetails;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

/**
 * Remembers which booking each idempotency key created, and with what request, so a
 * retried request can be answered without creating anything new.
 */
@Repository
public class IdempotencyKeyStore {

    /**
     * What one key was first used for.
     *
     * @param request   the details sent with the key the first time
     * @param bookingId the booking that request created
     */
    public record Entry(BookingDetails request, Long bookingId) {
    }

    private final Map<String, Entry> entries = new ConcurrentHashMap<>();

    /**
     * Finds what a key was first used for.
     */
    public Optional<Entry> find(String key) {
        return Optional.ofNullable(entries.get(key));
    }

    /**
     * Records what a key was first used for.
     */
    public void save(String key, Entry entry) {
        entries.put(key, entry);
    }
}
