package com.ninelives.safepaws.dto;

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
        @Email(message = "Email must be a valid email address")
        @Size(max = 255, message = "Email must be at most 255 characters")
        String email
) {
    public BoostRequest {
        // optional: empty means no confirmation email
        email = email == null || email.isBlank() ? null : email.strip();
    }

    /**
     * Never logs the card.
     */
    @Override
    public String toString() {
        return "BoostRequest[redacted]";
    }
}
