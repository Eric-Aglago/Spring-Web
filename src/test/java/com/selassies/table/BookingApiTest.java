package com.selassies.table;

import static org.hamcrest.Matchers.endsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.selassies.table.service.BookingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class BookingApiTest {

    private static final String KEY = "Idempotency-Key";
    private static final String BODY = """
            {"tableId":3,"date":"2099-12-24","time":"19:30","partySize":3,
             "guestName":"Yaa Boateng","phone":"0209988776"}
            """;

    @Autowired
    private MockMvc mockMvc;

    private ResultActions book(String key, String body) throws Exception {
        return mockMvc.perform(post("/api/bookings").header(KEY, key)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void createsABookingWithLocationAndHistory() throws Exception {
        book("key-1", BODY)
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/bookings/1")))
                .andExpect(header().doesNotExist("Idempotent-Replayed"))
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.guestName").value("Yaa Boateng"))
                .andExpect(jsonPath("$.phone").doesNotExist())
                .andExpect(jsonPath("$.history[0].type").value("CREATED"));
    }

    @Test
    void retryWithSameKeyReturnsTheSameBookingAndCreatesNothing() throws Exception {
        book("retry-key", BODY).andExpect(status().isCreated());

        book("retry-key", BODY)
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/bookings/1")))
                .andExpect(header().string("Idempotent-Replayed", "true"))
                .andExpect(jsonPath("$.id").value(1));

        mockMvc.perform(get("/api/bookings"))
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void rejectsReuseOfAKeyWithADifferentBody() throws Exception {
        book("reused-key", BODY).andExpect(status().isCreated());

        book("reused-key", BODY.replace("\"partySize\":3", "\"partySize\":4"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.status").value(422));

        mockMvc.perform(get("/api/bookings"))
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void refusesATableAlreadyBookedForAnOverlappingSitting() throws Exception {
        book("first", BODY).andExpect(status().isCreated());

        book("second", BODY.replace("19:30", "20:30"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value(
                        "Table 3 is already booked 19:30-21:30 on 2099-12-24"));
    }

    @Test
    void allowsTheNextSittingOnceThePreviousOneHasEnded() throws Exception {
        book("first", BODY).andExpect(status().isCreated());

        book("second", BODY.replace("19:30", "21:00").replace("\"tableId\":3", "\"tableId\":2"))
                .andExpect(status().isCreated());
        book("third", BODY.replace("19:30", "17:30"))
                .andExpect(status().isCreated());
    }

    @Test
    void refusesASittingThatClashesWithAnOriginalReservation() throws Exception {
        mockMvc.perform(post("/api/reservations").contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isCreated());

        book("new-key", BODY).andExpect(status().isConflict());
    }

    @Test
    void refusesAnUnknownTable() throws Exception {
        book("key-1", BODY.replace("\"tableId\":3", "\"tableId\":99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Table 99 not found"));
    }

    @Test
    void rejectsInvalidFieldsWithFieldDetail() throws Exception {
        book("key-1", "{\"tableId\":3,\"partySize\":0,\"guestName\":\"\",\"phone\":\"abc\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.date").exists())
                .andExpect(jsonPath("$.fields.time").exists())
                .andExpect(jsonPath("$.fields.partySize").exists())
                .andExpect(jsonPath("$.fields.guestName").exists())
                .andExpect(jsonPath("$.fields.phone").exists());
    }

    @Test
    void rejectsADateInThePast() throws Exception {
        book("key-1", BODY.replace("2099-12-24", "2020-01-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.date").exists());
    }

    @Test
    void rejectsAPartyLargerThanTheTable() throws Exception {
        book("key-1", BODY.replace("\"partySize\":3", "\"partySize\":5"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.partySize").value("exceeds the 4 seats at table T3"));
    }

    @Test
    void rejectsATimeOutsideOpeningHours() throws Exception {
        book("key-1", BODY.replace("19:30", "23:00"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.time").value("must be between 12:00 and 21:00"));
    }

    @Test
    void requiresAnIdempotencyKey() throws Exception {
        mockMvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON)
                        .content(BODY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields['Idempotency-Key']").value("is required"));
    }

    @Test
    void rejectsAnOverlongIdempotencyKey() throws Exception {
        book("k".repeat(BookingService.MAX_KEY_LENGTH + 1), BODY)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields['Idempotency-Key']").exists());
    }

    @Test
    void rejectsMalformedJsonInTheSharedErrorShape() throws Exception {
        book("key-1", "{not json")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void returnsNotFoundForAnUnknownBooking() throws Exception {
        mockMvc.perform(get("/api/bookings/42"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Booking 42 not found"));
    }

    @Test
    void rejectsANonNumericBookingId() throws Exception {
        mockMvc.perform(get("/api/bookings/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.id").exists());
    }

    @Test
    void listsBookingsFilteredByDateAndTable() throws Exception {
        book("a", BODY).andExpect(status().isCreated());
        book("b", BODY.replace("\"tableId\":3", "\"tableId\":2")).andExpect(status().isCreated());

        mockMvc.perform(get("/api/bookings").param("date", "2099-12-24").param("tableId", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].tableId").value(2));
    }

    @Test
    void cancellationKeepsTheBookingAndRecordsIt() throws Exception {
        book("key-1", BODY).andExpect(status().isCreated());

        mockMvc.perform(post("/api/bookings/1/cancellation"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.history.length()").value(2))
                .andExpect(jsonPath("$.history[1].type").value("CANCELLED"));

        mockMvc.perform(get("/api/bookings/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    void cancellingTwiceChangesNothing() throws Exception {
        book("key-1", BODY).andExpect(status().isCreated());
        mockMvc.perform(post("/api/bookings/1/cancellation")).andExpect(status().isOk());

        mockMvc.perform(post("/api/bookings/1/cancellation"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.history.length()").value(2));
    }

    @Test
    void cancellingFreesTheSittingForSomeoneElse() throws Exception {
        book("key-1", BODY).andExpect(status().isCreated());
        mockMvc.perform(post("/api/bookings/1/cancellation")).andExpect(status().isOk());

        book("key-2", BODY).andExpect(status().isCreated());
    }

    @Test
    void cancellingAnUnknownBookingReturnsNotFound() throws Exception {
        mockMvc.perform(post("/api/bookings/42/cancellation"))
                .andExpect(status().isNotFound());
    }
}
