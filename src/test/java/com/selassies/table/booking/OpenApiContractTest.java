package com.selassies.table.booking;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class OpenApiContractTest {

    private static final String CREATE = "$.paths['/api/bookings'].post.responses";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void documentsEveryOutcomeOfCreatingABooking() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(CREATE + "['201']").exists())
                .andExpect(jsonPath(CREATE + "['400']").exists())
                .andExpect(jsonPath(CREATE + "['404']").exists())
                .andExpect(jsonPath(CREATE + "['409']").exists())
                .andExpect(jsonPath(CREATE + "['422']").exists())
                .andExpect(jsonPath("$.components.schemas.ApiError").exists());
    }
}
