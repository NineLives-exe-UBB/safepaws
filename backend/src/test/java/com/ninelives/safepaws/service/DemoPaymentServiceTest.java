package com.ninelives.safepaws.service;

import com.ninelives.safepaws.dto.CardDetails;
import com.ninelives.safepaws.exception.PaymentException;
import com.ninelives.safepaws.model.DemoCard;
import com.ninelives.safepaws.repository.DemoCardRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DemoPaymentServiceTest {

    @Mock
    private DemoCardRepository demoCardRepository;

    @InjectMocks
    private DemoPaymentService paymentService;

    private CardDetails card(String number, int year) {
        return new CardDetails(
                number, "SafePaws Demo", 12, year, "123"
        );
    }

    private DemoCard storedCard(String number, int year,
                                String balance, boolean declined) {
        return new DemoCard(
                number, "SafePaws Demo", 12, year, "123",
                new BigDecimal(balance), declined
        );
    }

    private void expectError(CardDetails details, BigDecimal amount,
                             HttpStatus status, String message) {
        assertThatThrownBy(() -> paymentService.charge(details, amount))
                .isInstanceOfSatisfying(PaymentException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(status);
                    assertThat(ex.getMessage()).isEqualTo(message);
                });
    }

    @Test
    void validCardIsChargedSuccessfully() {
        String number = "4242424242424242";
        DemoCard demoCard = storedCard(number, 2030, "1000.00", false);

        when(demoCardRepository.findByCardNumberForUpdate(number))
                .thenReturn(Optional.of(demoCard));

        String last4 = paymentService.charge(
                card(number, 2030), new BigDecimal("9.99")
        );

        assertThat(last4).isEqualTo("4242");
        assertThat(demoCard.getBalance())
                .isEqualByComparingTo("990.01");
    }

    @Test
    void unknownCardIsRejected() {
        String number = "1111111111111111";

        when(demoCardRepository.findByCardNumberForUpdate(number))
                .thenReturn(Optional.empty());

        expectError(card(number, 2030), new BigDecimal("9.99"),
                HttpStatus.BAD_REQUEST, "Card details are invalid");
    }

    @Test
    void wrongCvcIsRejected() {
        String number = "4242424242424242";
        DemoCard demoCard = storedCard(number, 2030, "1000.00", false);

        when(demoCardRepository.findByCardNumberForUpdate(number))
                .thenReturn(Optional.of(demoCard));

        CardDetails wrong = new CardDetails(
                number, "SafePaws Demo", 12, 2030, "999"
        );

        expectError(wrong, new BigDecimal("9.99"),
                HttpStatus.BAD_REQUEST, "Card details are invalid");

        assertThat(demoCard.getBalance())
                .isEqualByComparingTo("1000.00");
    }

    @Test
    void anyHolderNameIsAccepted() {
        String number = "4242424242424242";

        when(demoCardRepository.findByCardNumberForUpdate(number))
                .thenReturn(Optional.of(
                        storedCard(number, 2030, "1000.00", false)
                ));

        CardDetails anyName = new CardDetails(
                number, "Ana Pop", 12, 2030, "123"
        );

        assertThat(paymentService.charge(anyName, new BigDecimal("9.99")))
                .isEqualTo("4242");
    }

    @Test
    void wrongExpirationDetailsAreRejected() {
        String number = "4242424242424242";

        when(demoCardRepository.findByCardNumberForUpdate(number))
                .thenReturn(Optional.of(
                        storedCard(number, 2030, "1000.00", false)
                ));

        expectError(card(number, 2029), new BigDecimal("9.99"),
                HttpStatus.BAD_REQUEST, "Card details are invalid");
    }

    @Test
    void expiredCardIsRejected() {
        String number = "4000000000000069";

        when(demoCardRepository.findByCardNumberForUpdate(number))
                .thenReturn(Optional.of(
                        storedCard(number, 2025, "1000.00", false)
                ));

        expectError(card(number, 2025), new BigDecimal("9.99"),
                HttpStatus.BAD_REQUEST, "The card has expired");
    }

    @Test
    void declinedCardIsRejected() {
        String number = "4000000000000002";

        when(demoCardRepository.findByCardNumberForUpdate(number))
                .thenReturn(Optional.of(
                        storedCard(number, 2030, "1000.00", true)
                ));

        expectError(card(number, 2030), new BigDecimal("9.99"),
                HttpStatus.PAYMENT_REQUIRED, "The card was declined");
    }

    @Test
    void insufficientFundsAreRejected() {
        String number = "4000000000009995";
        DemoCard demoCard = storedCard(number, 2030, "5.00", false);

        when(demoCardRepository.findByCardNumberForUpdate(number))
                .thenReturn(Optional.of(demoCard));

        expectError(card(number, 2030), new BigDecimal("9.99"),
                HttpStatus.PAYMENT_REQUIRED, "Insufficient funds");

        assertThat(demoCard.getBalance())
                .isEqualByComparingTo("5.00");
    }

    @Test
    void malformedCardNumberIsRejected() {
        expectError(card("1234", 2030), new BigDecimal("9.99"),
                HttpStatus.BAD_REQUEST, "Card details are invalid");

        verifyNoInteractions(demoCardRepository);
    }

    @Test
    void zeroAmountIsRejected() {
        expectError(card("4242424242424242", 2030), BigDecimal.ZERO,
                HttpStatus.BAD_REQUEST, "Invalid payment amount");

        verifyNoInteractions(demoCardRepository);
    }

    @Test
    void negativeAmountIsRejected() {
        expectError(card("4242424242424242", 2030),
                new BigDecimal("-9.99"),
                HttpStatus.BAD_REQUEST, "Invalid payment amount");

        verifyNoInteractions(demoCardRepository);
    }

    @Test
    void nullCardIsRejected() {
        expectError(null, new BigDecimal("9.99"),
                HttpStatus.BAD_REQUEST, "Card details are invalid");

        verifyNoInteractions(demoCardRepository);
    }
}
