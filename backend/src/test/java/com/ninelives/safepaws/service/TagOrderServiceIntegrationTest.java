package com.ninelives.safepaws.service;

import com.ninelives.safepaws.TestcontainersConfiguration;
import com.ninelives.safepaws.dto.CardDetails;
import com.ninelives.safepaws.dto.TagOrderRequest;
import com.ninelives.safepaws.dto.TagOrderResponse;
import com.ninelives.safepaws.model.PaymentMethod;
import com.ninelives.safepaws.model.TagColor;
import com.ninelives.safepaws.model.TagShape;
import com.ninelives.safepaws.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.time.Year;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * Orders against the real tag_order and payment tables (V10), so every database check runs.
 * Payment and email are mocked. Rolled back after each test.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({TestcontainersConfiguration.class, TagOrderService.class, CurrentUserService.class})
class TagOrderServiceIntegrationTest {

    private static final CardDetails CARD = new CardDetails("4242424242424242", "SafePaws Demo", 12, 2030, "123");

    @Autowired
    private TagOrderService tagOrderService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private DemoPaymentService demoPaymentService;

    @MockitoBean
    private EmailService emailService;

    private Long ana;

    @BeforeEach
    void logInAsAna() {
        ana = userRepository.findByEmail("ana@safepaws.dev").orElseThrow().getId();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(ana, null, List.of()));
    }

    @AfterEach
    void logOut() {
        SecurityContextHolder.clearContext();
    }

    private static TagOrderRequest order(PaymentMethod method, CardDetails card) {
        return new TagOrderRequest("Mira", TagShape.HEART, TagColor.GOLD, 2, "Ana Pop", null, "0712345678",
                "Str. Lalelelor 5", "Cluj-Napoca", "iasi", "700001", method, card);
    }

    @Test
    void aCashOnDeliveryOrderGetsANumberFromTheDatabaseAndNoPayment() {
        TagOrderResponse response = tagOrderService.place(order(PaymentMethod.CASH_ON_DELIVERY, null));

        assertThat(response.orderNumber()).matches("SP-" + Year.now() + "-\\d{4,}");
        Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT * FROM tag_order WHERE order_number = ?", response.orderNumber());
        assertThat(row.get("status")).isEqualTo("PLACED");
        assertThat(row.get("user_id")).isEqualTo(ana);
        assertThat(row.get("county")).isEqualTo("Iași");
        assertThat((BigDecimal) row.get("cod_fee")).isEqualByComparingTo("5");
        assertThat((BigDecimal) row.get("total")).isEqualByComparingTo("104");
        assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM payment WHERE tag_order_id = ?", Long.class,
                row.get("id"))).isZero();
    }

    @Test
    void aCardOrderSavesAPaymentForTheOrderAndNotForAnAnnouncement() {
        when(demoPaymentService.charge(any(), any())).thenReturn("4242");

        TagOrderResponse response = tagOrderService.place(order(PaymentMethod.CARD, CARD));

        Map<String, Object> payment = jdbcTemplate.queryForMap("""
                SELECT p.* FROM payment p JOIN tag_order t ON t.id = p.tag_order_id
                WHERE t.order_number = ?""", response.orderNumber());
        assertThat(payment.get("announcement_id")).isNull();
        assertThat(payment.get("user_id")).isEqualTo(ana);
        assertThat(payment.get("card_last4")).isEqualTo("4242");
        assertThat((BigDecimal) payment.get("amount")).isEqualByComparingTo("99");
    }

    @Test
    void consecutiveOrdersGetConsecutiveNumbers() {
        String first = tagOrderService.place(order(PaymentMethod.CASH_ON_DELIVERY, null)).orderNumber();
        String second = tagOrderService.place(order(PaymentMethod.CASH_ON_DELIVERY, null)).orderNumber();

        int firstNumber = Integer.parseInt(first.substring(first.lastIndexOf('-') + 1));
        assertThat(second).endsWith(String.format("%04d", firstNumber + 1));
    }
}
