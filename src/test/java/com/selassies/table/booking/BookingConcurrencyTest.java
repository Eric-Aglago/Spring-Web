package com.selassies.table.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

import com.selassies.table.dto.BookingRequest;
import com.selassies.table.exception.ConflictException;
import com.selassies.table.service.BookingResult;
import com.selassies.table.service.BookingService;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;

@SpringBootTest
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class BookingConcurrencyTest {

    private static final int THREADS = 8;
    private static final BookingRequest REQUEST = new BookingRequest(3L,
            LocalDate.of(2099, 12, 24), LocalTime.of(19, 30), 3, "Yaa Boateng", "0209988776");

    @Autowired
    private BookingService service;

    @Test
    void simultaneousRetriesWithOneKeyCreateOneBooking() throws Exception {
        List<Object> outcomes = runTogether(index -> service.create("same-key", REQUEST));

        assertAll(
                () -> assertThat(service.list(null, null)).hasSize(1),
                () -> assertThat(outcomes).allSatisfy(outcome ->
                        assertThat(((BookingResult) outcome).booking().id()).isEqualTo(1L)));
    }

    @Test
    void simultaneousRequestsForOneSittingBookItOnce() throws Exception {
        List<Object> outcomes = runTogether(index -> service.create("key-" + index, REQUEST));

        assertAll(
                () -> assertThat(service.list(null, null)).hasSize(1),
                () -> assertThat(outcomes)
                        .filteredOn(outcome -> outcome instanceof ConflictException)
                        .hasSize(THREADS - 1));
    }

    private interface Attempt {
        Object run(int index);
    }

    private List<Object> runTogether(Attempt attempt) throws InterruptedException {
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Object>> futures = new ArrayList<>();
        try (ExecutorService pool = Executors.newFixedThreadPool(THREADS)) {
            for (int i = 0; i < THREADS; i++) {
                int index = i;
                Callable<Object> task = () -> {
                    start.await();
                    try {
                        return attempt.run(index);
                    } catch (ConflictException ex) {
                        return ex;
                    }
                };
                futures.add(pool.submit(task));
            }
            start.countDown();
        }
        List<Object> outcomes = new ArrayList<>();
        for (Future<Object> future : futures) {
            try {
                outcomes.add(future.get());
            } catch (ExecutionException ex) {
                throw new IllegalStateException("Unexpected failure in a booking thread", ex);
            }
        }
        return outcomes;
    }
}
