package com.ninelives.safepaws.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.ninelives.safepaws.model.AnnouncementStatus;
import com.ninelives.safepaws.model.AnnouncementType;
import com.ninelives.safepaws.model.Species;

import java.time.LocalDateTime;
import java.util.List;

/**
 * One item of the announcement list: what the card and the map pin show, without the contact details.
 */
public record AnnouncementSummaryResponse(
        Long id,
        AnnouncementType type,
        String petName,
        Species species,
        String area,
        Double latitude,
        Double longitude,
        // only sent when the request has lat and lng
        @JsonInclude(JsonInclude.Include.NON_NULL)
        Double distanceKm,
        LocalDateTime eventDate,
        AnnouncementStatus status,
        LocalDateTime boostedUntil,
        Integer reward,
        List<PhotoSummary> photos
) {
    public record PhotoSummary(
            Long id,
            String url,
            boolean isMain
    ) {
    }
}
