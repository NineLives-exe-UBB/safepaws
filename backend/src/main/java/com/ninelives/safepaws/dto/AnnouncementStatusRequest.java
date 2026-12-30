package com.ninelives.safepaws.dto;

import com.ninelives.safepaws.model.AnnouncementStatus;
import jakarta.validation.constraints.NotNull;

/**
 * Body of PATCH /announcements/{id}/status.
 */
public record AnnouncementStatusRequest(

        @NotNull(message = "Status is required")
        AnnouncementStatus status
) {
}
