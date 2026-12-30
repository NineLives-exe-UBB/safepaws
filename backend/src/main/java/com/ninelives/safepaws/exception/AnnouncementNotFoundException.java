package com.ninelives.safepaws.exception;

/**
 * 404 for an announcement id that does not exist.
 */
public class AnnouncementNotFoundException extends NotFoundException {

    public AnnouncementNotFoundException(Long id) {
        super("Announcement not found with id: " + id);
    }
}
