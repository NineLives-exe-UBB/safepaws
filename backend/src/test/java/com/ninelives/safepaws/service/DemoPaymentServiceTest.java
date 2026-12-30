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

    private static final String VISA = "4242424242424242";
    private static final BigDecimal PRICE = new BigDecimal("9.99");
    private static final String INVALID_CARD = "Card details are invalid";

    @Mock
    private DemoCardRepository demoCardRepository;

    @InjectMocks
    private DemoPaymentService paymentService;

    private static CardDetails card(String number, int expYear) {
        return new CardDetails(number, "SafePaws Demo", 12, expYear, "123");
    }

    private DemoCard cardInTheDatabase(String number, int expYear, String balance, boolean alwaysDeclined) {
        DemoCard demoCard = new DemoCard(number, "SafePaws Demo", 12, expYear, "123",
                new BigDecimal(balance), alwaysDeclined);
        when(demoCardRepository.findByCardNumberForUpdate(number)).thenReturn(Optional.of(demoCard));
        return demoCard;
    }

    private void expectError(CardDetails card, BigDecimal amount, HttpStatus status, String message) {
        assertThatThrownBy(() -> paymentService.charge(card, amount))
                .isInstanceOfSatisfying(PaymentException.class, exception -> {
                    assertThat(exception.getStatus()).isEqualTo(status);
                    assertThat(exception.getMessage()).isEqualTo(message);
                });
    }

    @Test
    void validCardIsChargedSuccessfully() {
        DemoCard demoCard = cardInTheDatabase(VISA, 2030, "1000.00", false);

        assertThat(paymentService.charge(card(VISA, 2030), PRICE)).isEqualTo("4242");
        assertThat(demoCard.getBalance()).isEqualByComparingTo("990.01");
    }

    @Test
    void unknownCardIsRejected() {
        String unknown = "1111111111111111";
        when(demoCardRepository.findByCardNumberForUpdate(unknown)).thenReturn(Optional.empty());

        expectError(card(unknown, 2030), PRICE, HttpStatus.BAD_REQUEST, INVALID_CARD);
    }

    @Test
    void wrongCvcIsRejected() {
        DemoCard demoCard = cardInTheDatabase(VISA, 2030, "1000.00", false);
        CardDetails wrongCvc = new CardDetails(VISA, "SafePaws Demo", 12, 2030, "999");

        expectError(wrongCvc, PRICE, HttpStatus.BAD_REQUEST, INVALID_CARD);
        assertThat(demoCard.getBalance()).isEqualByComparingTo("1000.00");
    }

    @Test
    void anyHolderNameIsAccepted() {
        cardInTheDatabase(VISA, 2030, "1000.00", false);
        CardDetails otherName = new CardDetails(VISA, "Ana Pop", 12, 2030, "123");

        assertThat(paymentService.charge(otherName, PRICE)).isEqualTo("4242");
    }

    @Test
    void wrongExpirationDetailsAreRejected() {
        cardInTheDatabase(VISA, 2030, "1000.00", false);

        expectError(card(VISA, 2029), PRICE, HttpStatus.BAD_REQUEST, INVALID_CARD);
    }

    @Test
    void expiredCardIsRejected() {
        String expired = "4000000000000069";
        cardInTheDatabase(expired, 2025, "1000.00", false);

        expectError(card(expired, 2025), PRICE, HttpStatus.BAD_REQUEST, "The card has expired");
    }

    @Test
    void declinedCardIsRejected() {
        String declined = "4000000000000002";
        cardInTheDatabase(declined, 2030, "1000.00", true);

        expectError(card(declined, 2030), PRICE, HttpStatus.PAYMENT_REQUIRED, "The card was declined");
    }

    @Test
    void insufficientFundsAreRejected() {
        String almostEmpty = "4000000000009995";
        DemoCard demoCard = cardInTheDatabase(almostEmpty, 2030, "5.00", false);

        expectError(card(almostEmpty, 2030), PRICE, HttpStatus.PAYMENT_REQUIRED, "Insufficient funds");
        assertThat(demoCard.getBalance()).isEqualByComparingTo("5.00");
    }

    @Test
    void malformedCardNumberIsRejected() {
        expectError(card("1234", 2030), PRICE, HttpStatus.BAD_REQUEST, INVALID_CARD);
        verifyNoInteractions(demoCardRepository);
    }

    @Test
    void zeroAmountIsRejected() {
        expectError(card(VISA, 2030), BigDecimal.ZERO, HttpStatus.BAD_REQUEST, "Invalid payment amount");
        verifyNoInteractions(demoCardRepository);
    }

    @Test
    void negativeAmountIsRejected() {
        expectError(card(VISA, 2030), PRICE.negate(), HttpStatus.BAD_REQUEST, "Invalid payment amount");
        verifyNoInteractions(demoCardRepository);
    }

    @Test
    void nullCardIsRejected() {
        expectError(null, PRICE, HttpStatus.BAD_REQUEST, INVALID_CARD);
        verifyNoInteractions(demoCardRepository);
    }
}
