package com.ninelives.safepaws.dto;

import com.ninelives.safepaws.model.Sighting;

import java.time.LocalDateTime;

/**
 * One sighting of a lost pet, with the name of the user who added it.
 */
public record SightingResponse(
        Long id,
        Double latitude,
        Double longitude,
        LocalDateTime seenAt,
        String note,
        Reporter reporter,
        LocalDateTime createdAt
) {
    public record Reporter(
            Long id,
            String displayName
    ) {
    }

    public static SightingResponse from(Sighting sighting) {
        return new SightingResponse(
                sighting.getId(),
                sighting.getLatitude(),
                sighting.getLongitude(),
                ApiTime.toSeconds(sighting.getSeenAt()),
                sighting.getNote(),
                new Reporter(
                        sighting.getReporter().getId(),
                        sighting.getReporter().getDisplayName()
                ),
                ApiTime.toSeconds(sighting.getCreatedAt())
        );
    }
}
