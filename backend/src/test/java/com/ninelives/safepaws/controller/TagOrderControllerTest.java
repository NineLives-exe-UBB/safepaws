package com.ninelives.safepaws.controller;

import com.ninelives.safepaws.dto.TagOrderResponse;
import com.ninelives.safepaws.exception.InvalidRequestException;
import com.ninelives.safepaws.exception.PaymentException;
import com.ninelives.safepaws.model.PaymentMethod;
import com.ninelives.safepaws.model.TagColor;
import com.ninelives.safepaws.model.TagShape;
import com.ninelives.safepaws.service.TagOrderService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.math.BigDecimal;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * POST /api/tag-orders with the real security config (TestSecurityConfig logs in as user 1).
 */
@WebMvcTest(TagOrderController.class)
@Import(TestSecurityConfig.class)
class TagOrderControllerTest {

    private static final String CARD_ORDER = """
            {
              "petName": "Mira", "shape": "HEART", "color": "GOLD", "quantity": 2,
              "fullName": "Ana Pop", "email": "ana@example.com", "phone": "0712345678",
              "address": "Str. Lalelelor 5", "city": "Cluj-Napoca", "county": "Cluj", "postalCode": "400001",
              "paymentMethod": "CARD",
              "card": { "cardNumber": "4242424242424242", "holderName": "SafePaws Demo",
                        "expMonth": 12, "expYear": 2030, "cvc": "123" },
              "unitPrice": 1, "total": 1
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TagOrderService tagOrderService;

    private ResultActions postJson(String body) throws Exception {
        return mockMvc.perform(post("/api/tag-orders").contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void placingAnOrderReturns201WithTheServerPricesAndNoCard() throws Exception {
        when(tagOrderService.place(any())).thenReturn(new TagOrderResponse("SP-2026-0001", "Mira", TagShape.HEART,
                TagColor.GOLD, 2, new BigDecimal("42.00"), new BigDecimal("84.00"), new BigDecimal("15.00"),
                new BigDecimal("0.00"), new BigDecimal("99.00"), PaymentMethod.CARD, "3–5 working days"));

        postJson(CARD_ORDER)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderNumber").value("SP-2026-0001"))
                .andExpect(jsonPath("$.petName").value("Mira"))
                .andExpect(jsonPath("$.shape").value("HEART"))
                .andExpect(jsonPath("$.color").value("GOLD"))
                .andExpect(jsonPath("$.quantity").value(2))
                .andExpect(jsonPath("$.unitPrice").value(42.0))
                .andExpect(jsonPath("$.subtotal").value(84.0))
                .andExpect(jsonPath("$.shipping").value(15.0))
                .andExpect(jsonPath("$.codFee").value(0.0))
                .andExpect(jsonPath("$.total").value(99.0))
                .andExpect(jsonPath("$.paymentMethod").value("CARD"))
                .andExpect(jsonPath("$.estimatedDelivery").value("3–5 working days"))
                .andExpect(jsonPath("$.card").doesNotExist())
                .andExpect(content().string(not(containsString("4242424242424242"))));
    }

    @Test
    void anEmptyBodyListsEveryRequiredField() throws Exception {
        postJson("{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Some fields are invalid"))
                .andExpect(jsonPath("$.fieldErrors", hasSize(11)))
                .andExpect(jsonPath("$.fieldErrors[0].message").value("Address is required"))
                .andExpect(jsonPath("$.fieldErrors[10].message").value("Shape is required"));

        verify(tagOrderService, never()).place(any());
    }

    @Test
    void aWrongShapeOrColorListsTheAllowedValues() throws Exception {
        postJson(CARD_ORDER.replace("\"HEART\"", "\"STAR\""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("shape"))
                .andExpect(jsonPath("$.fieldErrors[0].message")
                        .value("Invalid value 'STAR', allowed values: ROUND, BONE, HEART"));
        postJson(CARD_ORDER.replace("\"GOLD\"", "\"RED\""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].message")
                        .value("Invalid value 'RED', allowed values: SILVER, PINK, TURQUOISE, GOLD"));
        postJson(CARD_ORDER.replace("\"CARD\"", "\"PAYPAL\""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("paymentMethod"));
    }

    @Test
    void invalidFieldsGiveClearMessages() throws Exception {
        String body = CARD_ORDER
                .replace("\"Mira\"", "\"Abcdefghijklm\"")
                .replace("\"quantity\": 2", "\"quantity\": 6")
                .replace("\"0712345678\"", "\"0212345678\"")
                .replace("\"county\": \"Cluj\"", "\"county\": \"Pest\"")
                .replace("\"400001\"", "\"4000\"")
                .replace("\"ana@example.com\"", "\"ana@\"");

        postJson(body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors", hasSize(6)))
                .andExpect(jsonPath("$.fieldErrors[0].message").value("County must be a Romanian county"))
                .andExpect(jsonPath("$.fieldErrors[1].message").value("Email must be a valid email address"))
                .andExpect(jsonPath("$.fieldErrors[2].message").value("Pet name must be at most 12 characters"))
                .andExpect(jsonPath("$.fieldErrors[3].message")
                        .value("Phone must be a Romanian mobile number: 07 followed by 8 digits"))
                .andExpect(jsonPath("$.fieldErrors[4].message").value("Postal code must have 6 digits"))
                .andExpect(jsonPath("$.fieldErrors[5].message").value("Quantity must be between 1 and 5"));
    }

    @Test
    void aCardOrderWithoutCardIs400() throws Exception {
        when(tagOrderService.place(any())).thenThrow(
                new InvalidRequestException("card", "Card details are required for a card payment"));

        postJson(CARD_ORDER)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("card"))
                .andExpect(jsonPath("$.fieldErrors[0].message").value("Card details are required for a card payment"));
    }

    @Test
    void paymentErrorsAreReturnedUnchanged() throws Exception {
        when(tagOrderService.place(any())).thenThrow(
                new PaymentException(HttpStatus.PAYMENT_REQUIRED, "Insufficient funds"));

        postJson(CARD_ORDER)
                .andExpect(status().isPaymentRequired())
                .andExpect(jsonPath("$.status").value(402))
                .andExpect(jsonPath("$.message").value("Insufficient funds"));
    }

    @Test
    void withoutAValidTokenItIs401() throws Exception {
        mockMvc.perform(post("/api/tag-orders").header(HttpHeaders.AUTHORIZATION, "Bearer not-a-token")
                        .contentType(MediaType.APPLICATION_JSON).content(CARD_ORDER))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Authentication is required"));

        verify(tagOrderService, never()).place(any());
    }
}
