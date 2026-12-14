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

@Service
public class DemoPaymentService {

    private final DemoCardRepository demoCardRepository;

    public DemoPaymentService(DemoCardRepository demoCardRepository) {
        this.demoCardRepository = demoCardRepository;
    }

    @Transactional
    public String charge(CardDetails card, BigDecimal amount) {

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new PaymentException(
                    HttpStatus.BAD_REQUEST, "Invalid payment amount"
            );
        }

        // Check the format before searching the database
        if (card == null
                || card.cardNumber() == null
                || !card.cardNumber().matches("[0-9]{16}")
                || card.holderName() == null
                || card.holderName().isBlank()
                || card.expMonth() == null
                || card.expMonth() < 1
                || card.expMonth() > 12
                || card.expYear() == null
                || card.expYear() < 2000
                || card.expYear() > 2099
                || card.cvc() == null
                || !card.cvc().matches("[0-9]{3}")) {
            throw invalidCard();
        }

        // Find and lock the card
        DemoCard demoCard = demoCardRepository
                .findByCardNumberForUpdate(card.cardNumber())
                .orElseThrow(this::invalidCard);

        // Verify the card details
        if (!demoCard.getCvc().equals(card.cvc())
                || !demoCard.getHolderName()
                        .equalsIgnoreCase(card.holderName().trim())
                || demoCard.getExpMonth() != card.expMonth()
                || demoCard.getExpYear() != card.expYear()) {
            throw invalidCard();
        }

        // Check expiration
        YearMonth expiration = YearMonth.of(
                demoCard.getExpYear(), demoCard.getExpMonth()
        );

        if (expiration.isBefore(YearMonth.now())) {
            throw new PaymentException(
                    HttpStatus.BAD_REQUEST, "The card has expired"
            );
        }

        // Check declined cards
        if (demoCard.isAlwaysDeclined()) {
            throw new PaymentException(
                    HttpStatus.PAYMENT_REQUIRED, "The card was declined"
            );
        }

        // Check available balance
        if (demoCard.getBalance().compareTo(amount) < 0) {
            throw new PaymentException(
                    HttpStatus.PAYMENT_REQUIRED, "Insufficient funds"
            );
        }

        // Deduct money from the demo card
        demoCard.setBalance(demoCard.getBalance().subtract(amount));

        // Return only the last four digits
        return card.cardNumber().substring(12);
    }

    private PaymentException invalidCard() {
        return new PaymentException(
                HttpStatus.BAD_REQUEST, "Card details are invalid"
        );
    }
}
