package com.ninelives.safepaws.dto;

import com.ninelives.safepaws.model.Photo;
import com.ninelives.safepaws.repository.PhotoMetadata;

import java.time.LocalDateTime;

/**
 * The details of one photo. The photo itself is served from its url, GET /photos/{id}.
 */
public record PhotoResponse(
        Long id,
        Long announcementId,
        String contentType,
        Long fileSize,
        String originalFileName,
        boolean isMain,
        String url,
        LocalDateTime uploadedAt
) {
    public static PhotoResponse from(Photo photo) {
        return new PhotoResponse(
                photo.getId(),
                photo.getAnnouncement().getId(),
                photo.getContentType(),
                photo.getFileSize(),
                photo.getOriginalFileName(),
                photo.isMain(),
                urlFor(photo.getId()),
                ApiTime.toSeconds(photo.getUploadedAt()));
    }

    public static PhotoResponse from(PhotoMetadata photo) {
        return new PhotoResponse(
                photo.id(),
                photo.announcementId(),
                photo.contentType(),
                photo.fileSize(),
                photo.originalFileName(),
                photo.isMain(),
                urlFor(photo.id()),
                ApiTime.toSeconds(photo.uploadedAt()));
    }

    public static String urlFor(Long photoId) {
        return "/photos/" + photoId;
    }
}
