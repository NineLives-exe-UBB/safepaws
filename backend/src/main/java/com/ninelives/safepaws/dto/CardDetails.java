package com.ninelives.safepaws.dto;

/**
 * A demo card, as typed in a checkout. The details are never logged and never saved;
 * only the last 4 digits are kept with the payment.
 */
public record CardDetails(
        String cardNumber,
        String holderName,
        Integer expMonth,
        Integer expYear,
        String cvc
) {
    @Override
    public String toString() {
        // never log the card
        return "CardDetails[redacted]";
    }
}
