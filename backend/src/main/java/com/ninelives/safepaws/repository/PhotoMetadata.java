package com.ninelives.safepaws.repository;

import java.time.LocalDateTime;

/**
 * A photo without its bytes: enough for the responses, so loading a list never reads the images.
 */
public record PhotoMetadata(
        Long id,
        Long announcementId,
        String contentType,
        Long fileSize,
        String originalFileName,
        boolean isMain,
        LocalDateTime uploadedAt
) {
}
