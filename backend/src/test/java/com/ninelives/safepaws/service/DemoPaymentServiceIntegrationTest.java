package com.ninelives.safepaws.service;

import com.ninelives.safepaws.TestcontainersConfiguration;
import com.ninelives.safepaws.dto.CardDetails;
import com.ninelives.safepaws.exception.PaymentException;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({
        TestcontainersConfiguration.class,
        DemoPaymentService.class
})
class DemoPaymentServiceIntegrationTest {

    private static final String VALID_CARD = "4242424242424242";

    @Autowired
    private DemoPaymentService paymentService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private CardDetails validCard() {
        return new CardDetails(
                VALID_CARD, "SafePaws Demo", 12, 2030, "123"
        );
    }

    private BigDecimal balance(String cardNumber) {
        return jdbcTemplate.queryForObject(
                "SELECT balance FROM demo_card WHERE card_number = ?",
                BigDecimal.class,
                cardNumber
        );
    }

    @Test
    void successfulPaymentUpdatesDatabaseBalance() {
        BigDecimal before = balance(VALID_CARD);

        String last4 = paymentService.charge(
                validCard(), new BigDecimal("9.99")
        );

        entityManager.flush();
        entityManager.clear();

        assertThat(last4).isEqualTo("4242");

        assertThat(balance(VALID_CARD))
                .isEqualByComparingTo(
                        before.subtract(new BigDecimal("9.99"))
                );
    }

    @Test
    void declinedPaymentDoesNotChangeBalance() {
        String declinedNumber = "4000000000000002";
        BigDecimal before = balance(declinedNumber);

        CardDetails declinedCard = new CardDetails(
                declinedNumber, "SafePaws Demo", 12, 2030, "123"
        );

        assertThatThrownBy(() -> paymentService.charge(
                declinedCard, new BigDecimal("9.99")
        )).isInstanceOfSatisfying(
                PaymentException.class,
                ex -> assertThat(ex.getStatus())
                        .isEqualTo(HttpStatus.PAYMENT_REQUIRED)
        );

        assertThat(balance(declinedNumber))
                .isEqualByComparingTo(before);
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void failedTransactionRollsBackPayment() {
        BigDecimal before = balance(VALID_CARD);

        TransactionTemplate transaction = new TransactionTemplate(
                transactionManager
        );

        assertThatThrownBy(() -> transaction.executeWithoutResult(status -> {
            paymentService.charge(
                    validCard(), new BigDecimal("9.99")
            );

            // Simulate a failure after charging the card
            throw new IllegalStateException("Later operation failed");
        })).isInstanceOf(IllegalStateException.class);

        assertThat(balance(VALID_CARD))
                .isEqualByComparingTo(before);
    }
}
