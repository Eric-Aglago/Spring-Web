package com.selassies.table.booking;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Pins inherited behaviour of the original endpoints that the shipped tests do not cover,
 * so the new error handling cannot change it.
 */
@SpringBootTest
@AutoConfigureMockMvc
class OriginalEndpointsUnchangedTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void malformedJsonOnOriginalEndpointStillGivesAnEmpty400() throws Exception {
        mockMvc.perform(post("/api/reservations").contentType(MediaType.APPLICATION_JSON)
                        .content("{not json"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(""));
    }

    @Test
    void nonNumericIdOnOriginalEndpointStillGivesAnEmpty400() throws Exception {
        mockMvc.perform(get("/api/tables/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(""));
    }
}
