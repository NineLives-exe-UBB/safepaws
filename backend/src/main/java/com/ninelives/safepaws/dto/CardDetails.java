package com.ninelives.safepaws.dto;

public record CardDetails(
        String cardNumber,
        String holderName,
        Integer expMonth,
        Integer expYear,
        String cvc
) {
    @Override
    public String toString() {
        return "CardDetails[redacted]";
    }
}
