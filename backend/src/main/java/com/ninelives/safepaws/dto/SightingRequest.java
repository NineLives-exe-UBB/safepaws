package com.ninelives.safepaws.dto;

import com.ninelives.safepaws.validation.CoordinateRules;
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

        @NotNull(message = CoordinateRules.LATITUDE_REQUIRED_MESSAGE)
        @DecimalMin(value = CoordinateRules.MIN_LATITUDE, message = CoordinateRules.LATITUDE_RANGE_MESSAGE)
        @DecimalMax(value = CoordinateRules.MAX_LATITUDE, message = CoordinateRules.LATITUDE_RANGE_MESSAGE)
        Double latitude,

        @NotNull(message = CoordinateRules.LONGITUDE_REQUIRED_MESSAGE)
        @DecimalMin(value = CoordinateRules.MIN_LONGITUDE, message = CoordinateRules.LONGITUDE_RANGE_MESSAGE)
        @DecimalMax(value = CoordinateRules.MAX_LONGITUDE, message = CoordinateRules.LONGITUDE_RANGE_MESSAGE)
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
