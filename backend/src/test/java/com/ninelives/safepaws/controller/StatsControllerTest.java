package com.ninelives.safepaws.controller;

import com.ninelives.safepaws.dto.StatsResponse;
import com.ninelives.safepaws.service.StatsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(StatsController.class)
@Import(TestSecurityConfig.class)
class StatsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private StatsService statsService;

    @Test
    void getStatsIsPublicAndReturnsCounts() throws Exception {
        when(statsService.getStats()).thenReturn(new StatsResponse(5, 7, 9, 4, 3));

        mockMvc.perform(get("/api/stats").header("Authorization", ""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reunited").value(5))
                .andExpect(jsonPath("$.activeLost").value(7))
                .andExpect(jsonPath("$.activeFound").value(9))
                .andExpect(jsonPath("$.sightings").value(4))
                .andExpect(jsonPath("$.users").value(3));
    }
}
