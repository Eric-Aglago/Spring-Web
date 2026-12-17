package com.selassies.table.booking;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class AvailabilityApiTest {

    private static final int SITTINGS_PER_DAY = 19;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void listsEverySittingOnAnEmptyDay() throws Exception {
        mockMvc.perform(get("/api/tables/3/availability").param("date", "2099-12-24"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sittingMinutes").value(120))
                .andExpect(jsonPath("$.freeSittings.length()").value(SITTINGS_PER_DAY))
                .andExpect(jsonPath("$.freeSittings[0]").value("12:00:00"));
    }

    @Test
    void leavesOutSittingsThatOverlapABooking() throws Exception {
        mockMvc.perform(post("/api/bookings").header("Idempotency-Key", "k1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"tableId":3,"date":"2099-12-24","time":"19:00","partySize":2,
                                 "guestName":"Esi","phone":"0209988776"}
                                """))
                .andExpect(status().isCreated());

        // 19:00 holds the table until 21:00, so starts 17:30 to 20:30 are taken.
        mockMvc.perform(get("/api/tables/3/availability").param("date", "2099-12-24"))
                .andExpect(jsonPath("$.freeSittings.length()").value(SITTINGS_PER_DAY - 7))
                .andExpect(jsonPath("$.freeSittings[10]").value("17:00:00"))
                .andExpect(jsonPath("$.freeSittings[11]").value("21:00:00"));
    }

    @Test
    void returnsNotFoundForAnUnknownTable() throws Exception {
        mockMvc.perform(get("/api/tables/99/availability").param("date", "2099-12-24"))
                .andExpect(status().isNotFound());
    }

    @Test
    void requiresADate() throws Exception {
        mockMvc.perform(get("/api/tables/3/availability"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.date").value("is required"));
    }
}
