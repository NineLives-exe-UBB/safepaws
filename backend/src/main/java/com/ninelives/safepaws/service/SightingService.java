package com.ninelives.safepaws.service;

import com.ninelives.safepaws.dto.SightingRequest;
import com.ninelives.safepaws.dto.SightingResponse;
import com.ninelives.safepaws.exception.AnnouncementNotFoundException;
import com.ninelives.safepaws.exception.InvalidRequestException;
import com.ninelives.safepaws.model.Announcement;
import com.ninelives.safepaws.model.AnnouncementStatus;
import com.ninelives.safepaws.model.AnnouncementType;
import com.ninelives.safepaws.model.Sighting;
import com.ninelives.safepaws.model.User;
import com.ninelives.safepaws.repository.AnnouncementRepository;
import com.ninelives.safepaws.repository.SightingRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * "I saw it here" sightings: the trail of a lost pet on the map. Reading is public; adding and
 * deleting need a logged-in user.
 */
@Service
public class SightingService {

    static final String ONLY_ACTIVE_LOST = "Sightings can only be added to active lost pet announcements";
    static final String SIGHTING_NOT_FOUND = "Sighting not found with id: ";
    static final String CANNOT_DELETE = "You can only delete your own sightings or sightings on your announcements";

    private final SightingRepository sightingRepository;
    private final AnnouncementRepository announcementRepository;
    private final AnnouncementOwnershipService ownershipService;

    public SightingService(SightingRepository sightingRepository,
                           AnnouncementRepository announcementRepository,
                           AnnouncementOwnershipService ownershipService) {
        this.sightingRepository = sightingRepository;
        this.announcementRepository = announcementRepository;
        this.ownershipService = ownershipService;
    }

    @Transactional
    public SightingResponse create(Long announcementId, SightingRequest request) {
        User reporter = ownershipService.currentUser();
        Announcement announcement = findAnnouncement(announcementId);

        if (announcement.getType() != AnnouncementType.LOST
                || announcement.getStatus() != AnnouncementStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ONLY_ACTIVE_LOST);
        }

        // only the service knows when the pet was lost; "not in the future" is checked by @PastOrPresent
        if (request.seenAt().isBefore(announcement.getEventDate())) {
            throw new InvalidRequestException("seenAt", "Seen at cannot be before the pet was lost");
        }

        Sighting sighting = new Sighting(announcement, reporter, request.latitude(), request.longitude(),
                request.seenAt(), request.note());
        return SightingResponse.from(sightingRepository.saveAndFlush(sighting));
    }

    @Transactional(readOnly = true)
    public List<SightingResponse> findByAnnouncementId(Long announcementId) {
        findAnnouncement(announcementId); // 404 for an announcement that does not exist
        return sightingRepository.findByAnnouncementId(announcementId).stream()
                .map(SightingResponse::from)
                .toList();
    }

    /**
     * The person who added the sighting can delete it, and so can the owner of the announcement.
     */
    @Transactional
    public void delete(Long sightingId) {
        Long currentUserId = ownershipService.currentUserId();
        Sighting sighting = sightingRepository.findById(sightingId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, SIGHTING_NOT_FOUND + sightingId));

        Long reporterId = sighting.getReporter().getId();
        Long ownerId = sighting.getAnnouncement().getOwner().getId();
        if (!currentUserId.equals(reporterId) && !currentUserId.equals(ownerId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, CANNOT_DELETE);
        }
        sightingRepository.delete(sighting);
    }

    private Announcement findAnnouncement(Long id) {
        return announcementRepository.findById(id)
                .orElseThrow(() -> new AnnouncementNotFoundException(id));
    }
}