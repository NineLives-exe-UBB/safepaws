package com.ninelives.safepaws.dto;

import com.ninelives.safepaws.model.Announcement;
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

    public static NotificationResponse from(Notification notification) {
        Announcement announcement = notification.getAnnouncement();
        return new NotificationResponse(
                notification.getId(),
                new AnnouncementSummary(announcement.getId(), announcement.getType(), announcement.getSpecies(),
                        announcement.getPetName(), announcement.getArea()),
                ApiTime.toSeconds(notification.getCreatedAt()),
                notification.getReadAt() != null
        );
    }
}
