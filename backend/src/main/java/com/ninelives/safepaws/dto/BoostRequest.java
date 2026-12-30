package com.ninelives.safepaws.dto;

import com.ninelives.safepaws.validation.EmailRules;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Body of POST /announcements/{id}/boost: the demo card, in the same shape as the card of a tag order,
 * and an optional email for the confirmation. The card itself is checked by DemoPaymentService.
 */
public record BoostRequest(

        @NotNull(message = "Card details are required")
        CardDetails card,

        @Size(max = EmailRules.MAX_LENGTH, message = EmailRules.MAX_LENGTH_MESSAGE)
        @Email(regexp = EmailRules.PATTERN, message = EmailRules.MESSAGE)
        String email
) {
    public BoostRequest {
        // optional: empty means no confirmation email
        email = email == null || email.isBlank() ? null : email.strip();
    }

    @Override
    public String toString() {
        // never log the card
        return "BoostRequest[redacted]";
    }
}
