package com.ninelives.safepaws.dto;

import com.ninelives.safepaws.model.AnnouncementType;
import com.ninelives.safepaws.model.Notification;
import com.ninelives.safepaws.model.Species;

import java.time.LocalDateTime;

/**
 * One item in GET /notifications (last 50, newest first).
 */
public record NotificationResponse(
        Long id,
        AnnouncementSummary announcement,
        LocalDateTime createdAt,
        boolean read
) {

    public record AnnouncementSummary(
            Long id,
            AnnouncementType type,
            Species species,
            String petName,
            String area
    ) {
    }

    public static NotificationResponse from(Notification n) {
        var a = n.getAnnouncement();
        return new NotificationResponse(
                n.getId(),
                new AnnouncementSummary(a.getId(), a.getType(), a.getSpecies(), a.getPetName(), a.getArea()),
                ApiTime.toSeconds(n.getCreatedAt()),
                n.getReadAt() != null
        );
    }
}
