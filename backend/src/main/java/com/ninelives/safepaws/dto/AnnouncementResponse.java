package com.ninelives.safepaws.dto;

import com.ninelives.safepaws.model.AnnouncementStatus;
import com.ninelives.safepaws.model.AnnouncementType;
import com.ninelives.safepaws.model.Species;

import java.time.LocalDateTime;
import java.util.List;

/**
 * One announcement with every detail and its photos, as GET /announcements/{id} returns it.
 */
public record AnnouncementResponse(
        Long id,
        Long ownerId,
        AnnouncementType type,
        Species species,
        String petName,
        String breed,
        String color,
        String distinctiveMarks,
        LocalDateTime eventDate,
        Double latitude,
        Double longitude,
        String area,
        String contactName,
        String contactPhone,
        Integer reward,
        AnnouncementStatus status,
        LocalDateTime boostedUntil,
        LocalDateTime createdAt,
        List<PhotoResponse> photos
) {
}
