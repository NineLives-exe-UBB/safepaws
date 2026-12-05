package com.ninelives.safepaws.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/**
 * Body of POST /announcements/{id}/sightings. The note is optional and trimmed.
 */
public record SightingRequest(

        @NotNull(message = "Latitude is required")
        @DecimalMin(value = "-90.0", message = "Latitude must be between -90 and 90")
        @DecimalMax(value = "90.0", message = "Latitude must be between -90 and 90")
        Double latitude,

        @NotNull(message = "Longitude is required")
        @DecimalMin(value = "-180.0", message = "Longitude must be between -180 and 180")
        @DecimalMax(value = "180.0", message = "Longitude must be between -180 and 180")
        Double longitude,

        @NotNull(message = "Seen at is required")
        @PastOrPresent(message = "Seen at cannot be in the future")
        LocalDateTime seenAt,

        @Size(max = 500, message = "Note must be at most 500 characters")
        String note
) {
    public SightingRequest {
        // spaces around the note are not part of it, and a note of only spaces is no note
        note = note == null || note.isBlank() ? null : note.strip();
    }
}
