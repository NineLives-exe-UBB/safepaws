package com.ninelives.safepaws.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

public record BoostRequest(
        String cardNumber,
        String holderName,
        Integer expMonth,
        Integer expYear,
        String cvc,

        @Email(message = "Email must be a valid email address")
        @Size(max = 255, message = "Email must be at most 255 characters")
        String email
) {

    public BoostRequest {
        email = email == null || email.isBlank()
                ? null
                : email.trim();
    }

    public CardDetails cardDetails() {
        return new CardDetails(
                cardNumber,
                holderName,
                expMonth,
                expYear,
                cvc
        );
    }

    @Override
    public String toString() {
        return "BoostRequest[redacted]";
    }
}
