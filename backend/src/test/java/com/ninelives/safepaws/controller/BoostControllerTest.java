package com.ninelives.safepaws.controller;

import com.ninelives.safepaws.dto.AnnouncementResponse;
import com.ninelives.safepaws.dto.CardDetails;
import com.ninelives.safepaws.model.AnnouncementStatus;
import com.ninelives.safepaws.model.AnnouncementType;
import com.ninelives.safepaws.model.Species;
import com.ninelives.safepaws.service.BoostService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BoostController.class)
@Import(TestSecurityConfig.class)
class BoostControllerTest {

    private static final String VALID_REQUEST = """
            {
              "card": {
                "cardNumber": "4242424242424242",
                "holderName": "SafePaws Demo",
                "expMonth": 12,
                "expYear": 2030,
                "cvc": "123"
              },
              "email": " buyer@example.com "
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BoostService boostService;

    private static AnnouncementResponse boostedResponse() {
        return new AnnouncementResponse(
                9L, 5L, AnnouncementType.LOST, Species.CAT,
                "Mira", null, null, null,
                LocalDateTime.of(2026, 12, 14, 9, 0),
                null, null, "Cluj-Napoca",
                "Test Owner", null, null,
                AnnouncementStatus.ACTIVE,
                LocalDateTime.of(2026, 12, 21, 10, 0),
                LocalDateTime.of(2026, 12, 14, 10, 0),
                List.of()
        );
    }

    @Test
    void validRequestReturnsUpdatedAnnouncement() throws Exception {
        when(boostService.boost(
                eq(9L), any(CardDetails.class), eq("buyer@example.com")
        )).thenReturn(boostedResponse());

        mockMvc.perform(post("/announcements/9/boost")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_REQUEST))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(9))
                .andExpect(jsonPath("$.boostedUntil")
                        .value("2026-12-21T10:00:00"))
                .andExpect(jsonPath("$.cardNumber").doesNotExist())
                .andExpect(jsonPath("$.cvc").doesNotExist());

        verify(boostService).boost(
                eq(9L),
                eq(new CardDetails(
                        "4242424242424242",
                        "SafePaws Demo",
                        12, 2030, "123"
                )),
                eq("buyer@example.com")
        );
    }

    @Test
    void optionalEmailCanBeBlank() throws Exception {
        String request = VALID_REQUEST.replace(
                " buyer@example.com ", "   "
        );

        mockMvc.perform(post("/announcements/9/boost")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isOk());

        verify(boostService).boost(
                eq(9L), any(CardDetails.class), isNull()
        );
    }

    @Test
    void invalidEmailReturns400() throws Exception {
        String request = VALID_REQUEST.replace(
                " buyer@example.com ", "invalid-email"
        );

        mockMvc.perform(post("/announcements/9/boost")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field")
                        .value("email"));

        verify(boostService, never()).boost(
                any(), any(), any()
        );
    }

    @Test
    void missingCardReturns400() throws Exception {
        mockMvc.perform(post("/announcements/9/boost")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"buyer@example.com\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("card"))
                .andExpect(jsonPath("$.fieldErrors[0].message").value("Card details are required"));

        verify(boostService, never()).boost(any(), any(), any());
    }

    @Test
    void unauthenticatedRequestReturns401() throws Exception {
        mockMvc.perform(post("/announcements/9/boost")
                        .header("Authorization", "")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_REQUEST))
                .andExpect(status().isUnauthorized());

        verify(boostService, never()).boost(
                any(), any(), any()
        );
    }
}
