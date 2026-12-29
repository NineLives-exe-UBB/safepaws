package com.ninelives.safepaws.service;

import com.ninelives.safepaws.dto.CardDetails;
import com.ninelives.safepaws.exception.PaymentException;
import com.ninelives.safepaws.model.DemoCard;
import com.ninelives.safepaws.repository.DemoCardRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.YearMonth;

/**
 * Demo payments: the card is checked against the test cards of the demo_card table, never a real one,
 * and the amount is taken from its balance. Wrong details or an expired card give 400; a declined card
 * or too little money give 402. Only the last 4 digits come back, the only part that is ever saved.
 */
@Service
public class DemoPaymentService {

    private final DemoCardRepository demoCardRepository;

    public DemoPaymentService(DemoCardRepository demoCardRepository) {
        this.demoCardRepository = demoCardRepository;
    }

    @Transactional
    public String charge(CardDetails card, BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw new PaymentException(HttpStatus.BAD_REQUEST, "Invalid payment amount");
        }
        // the format first, so a malformed card never reaches the database
        if (!hasValidFormat(card)) {
            throw invalidCard();
        }

        // locked, so two payments at the same time cannot both spend the same balance
        DemoCard demoCard = demoCardRepository.findByCardNumberForUpdate(card.cardNumber())
                .orElseThrow(DemoPaymentService::invalidCard);
        if (!demoCard.getCvc().equals(card.cvc())
                || demoCard.getExpMonth() != card.expMonth()
                || demoCard.getExpYear() != card.expYear()) {
            throw invalidCard();
        }
        if (YearMonth.of(demoCard.getExpYear(), demoCard.getExpMonth()).isBefore(YearMonth.now())) {
            throw new PaymentException(HttpStatus.BAD_REQUEST, "The card has expired");
        }
        if (demoCard.isAlwaysDeclined()) {
            throw new PaymentException(HttpStatus.PAYMENT_REQUIRED, "The card was declined");
        }
        if (demoCard.getBalance().compareTo(amount) < 0) {
            throw new PaymentException(HttpStatus.PAYMENT_REQUIRED, "Insufficient funds");
        }

        demoCard.setBalance(demoCard.getBalance().subtract(amount));
        return card.cardNumber().substring(12);
    }

    private static boolean hasValidFormat(CardDetails card) {
        return card != null
                && card.cardNumber() != null && card.cardNumber().matches("\\d{16}")
                && card.holderName() != null && !card.holderName().isBlank()
                && card.expMonth() != null && card.expMonth() >= 1 && card.expMonth() <= 12
                && card.expYear() != null && card.expYear() >= 2000 && card.expYear() <= 2099
                && card.cvc() != null && card.cvc().matches("\\d{3}");
    }

    private static PaymentException invalidCard() {
        return new PaymentException(HttpStatus.BAD_REQUEST, "Card details are invalid");
    }
}
