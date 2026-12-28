package com.ninelives.safepaws.service;

import com.ninelives.safepaws.dto.AnnouncementFilter;
import com.ninelives.safepaws.dto.AnnouncementRequest;
import com.ninelives.safepaws.dto.AnnouncementResponse;
import com.ninelives.safepaws.dto.AnnouncementSummaryResponse;
import com.ninelives.safepaws.dto.ApiTime;
import com.ninelives.safepaws.dto.ErrorResponse;
import com.ninelives.safepaws.dto.PhotoResponse;
import com.ninelives.safepaws.exception.AnnouncementNotFoundException;
import com.ninelives.safepaws.exception.InvalidRequestException;
import com.ninelives.safepaws.model.Announcement;
import com.ninelives.safepaws.model.AnnouncementStatus;
import com.ninelives.safepaws.repository.AnnouncementRepository;
import com.ninelives.safepaws.repository.AnnouncementSpecifications;
import com.ninelives.safepaws.repository.PhotoMetadata;
import com.ninelives.safepaws.repository.PhotoRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Announcements: the search with filters and distance, the details, posting, editing and the status.
 */
@Service
public class AnnouncementService {

    private final AnnouncementRepository announcementRepository;
    private final PhotoRepository photoRepository;
    private final CurrentUserService currentUserService;
    private final NotificationService notificationService;

    public AnnouncementService(AnnouncementRepository announcementRepository,
                               PhotoRepository photoRepository,
                               CurrentUserService currentUserService,
                               NotificationService notificationService) {
        this.announcementRepository = announcementRepository;
        this.photoRepository = photoRepository;
        this.currentUserService = currentUserService;
        this.notificationService = notificationService;
    }

    @Transactional
    public AnnouncementResponse create(AnnouncementRequest request) {
        Announcement announcement = toEntity(request);
        announcement.setOwner(currentUserService.currentUser());

        Announcement saved = announcementRepository.save(announcement);

        // everyone whose notification area contains the announcement gets a notification (ADR 015)
        notificationService.notifyUsersInArea(saved);

        // photos are uploaded separately, after the announcement exists
        return toResponse(saved, List.of());
    }

    @Transactional(readOnly = true)
    public List<AnnouncementSummaryResponse> findAll(AnnouncementFilter filter) {
        List<ErrorResponse.FieldError> errors = filter.validate();
        if (!errors.isEmpty()) {
            throw new InvalidRequestException(errors);
        }

        AnnouncementFilter.Sort sort = filter.sortOrDefault();
        List<Announcement> announcements = announcementRepository.findAll(
                AnnouncementSpecifications.matching(filter), databaseOrder(sort));

        List<Match> matches = announcements.stream()
                .map(announcement -> new Match(announcement, distanceFrom(filter, announcement)))
                .filter(match -> match.distanceKm() == null || match.distanceKm() <= filter.radiusKmOrDefault())
                .toList();
        if (sort == AnnouncementFilter.Sort.CLOSEST) {
            // a stable sort: equal distances keep the database order, newest event first
            matches = matches.stream().sorted(Comparator.comparingDouble(Match::distanceKm)).toList();
        }

        matches = boostedFirst(matches, LocalDateTime.now());

        if (matches.isEmpty()) {
            return List.of();
        }

        Map<Long, List<PhotoMetadata>> photosByAnnouncement =
                photosOf(matches.stream().map(match -> match.announcement().getId()).toList());

        return matches.stream()
                .map(match -> toSummaryResponse(match.announcement(), roundToOneDecimal(match.distanceKm()),
                        photosByAnnouncement.getOrDefault(match.announcement().getId(), List.of())))
                .toList();
    }

    /**
     * Every announcement of the logged-in user, active and resolved, newest event first (like the list's
     * "newest", ties by highest id), in the same format as GET /announcements.
     */
    @Transactional(readOnly = true)
    public List<AnnouncementSummaryResponse> findMine() {
        List<Announcement> announcements = announcementRepository.findByOwner_Id(
                currentUserService.currentUserId(), databaseOrder(AnnouncementFilter.Sort.NEWEST));
        if (announcements.isEmpty()) {
            return List.of();
        }

        Map<Long, List<PhotoMetadata>> photosByAnnouncement =
                photosOf(announcements.stream().map(Announcement::getId).toList());

        return announcements.stream()
                .map(announcement -> toSummaryResponse(announcement, null,
                        photosByAnnouncement.getOrDefault(announcement.getId(), List.of())))
                .toList();
    }

    /**
     * One query for the photos of every announcement, instead of one per announcement.
     */
    private Map<Long, List<PhotoMetadata>> photosOf(List<Long> announcementIds) {
        return photoRepository.findMetadataByAnnouncementIds(announcementIds).stream()
                .collect(Collectors.groupingBy(PhotoMetadata::announcementId));
    }

    /**
     * An announcement that passed the filter, with its exact distance when a location was sent.
     */
    private record Match(Announcement announcement, Double distanceKm) {
    }

    /**
     * Boosted announcements come first. The sort is stable, so each group keeps the order it had.
     */
    private static List<Match> boostedFirst(List<Match> matches, LocalDateTime now) {
        return matches.stream()
                .sorted(Comparator.comparing((Match match) -> !match.announcement().isBoostedAt(now)))
                .toList();
    }

    /**
     * "newest" and "oldest" are about eventDate, the date shown on the card; ties go by id.
     */
    private static Sort databaseOrder(AnnouncementFilter.Sort sort) {
        return sort == AnnouncementFilter.Sort.OLDEST
                ? Sort.by(Sort.Order.asc("eventDate"), Sort.Order.asc("id"))
                : Sort.by(Sort.Order.desc("eventDate"), Sort.Order.desc("id"));
    }

    private static Double distanceFrom(AnnouncementFilter filter, Announcement announcement) {
        if (!filter.hasLocation()) {
            return null;
        }
        return GeoDistance.km(filter.lat(), filter.lng(), announcement.getLatitude(), announcement.getLongitude());
    }

    private static Double roundToOneDecimal(Double value) {
        return value == null ? null : Math.round(value * 10) / 10.0;
    }

    @Transactional(readOnly = true)
    public AnnouncementResponse findById(Long id) {
        Announcement announcement = findAnnouncement(id);
        return toResponse(announcement, photoRepository.findMetadataByAnnouncementIds(List.of(id)));
    }

    @Transactional
    public AnnouncementResponse updateStatus(Long id, AnnouncementStatus status) {
        Announcement announcement = findAnnouncement(id);
        currentUserService.requireOwner(announcement);

        announcement.setStatus(status);
        Announcement saved = announcementRepository.save(announcement);
        return toResponse(saved, photoRepository.findMetadataByAnnouncementIds(List.of(id)));
    }

    /**
     * Replaces every field of the announcement with the request, like a new POST would set them.
     * The status, the photos, the owner and createdAt stay as they are.
     */
    @Transactional
    public AnnouncementResponse update(Long id, AnnouncementRequest request) {
        Announcement announcement = findAnnouncement(id);
        currentUserService.requireOwner(announcement);

        copyFields(request, announcement);
        Announcement saved = announcementRepository.save(announcement);
        return toResponse(saved, photoRepository.findMetadataByAnnouncementIds(List.of(id)));
    }

    private Announcement toEntity(AnnouncementRequest request) {
        Announcement announcement = new Announcement();
        copyFields(request, announcement);
        // status defaults to ACTIVE and createdAt is set on insert
        return announcement;
    }

    /**
     * Every field a user types in the form; shared by create and edit so they always match.
     */
    private static void copyFields(AnnouncementRequest request, Announcement announcement) {
        announcement.setType(request.type());
        announcement.setSpecies(request.species());
        announcement.setPetName(request.petName());
        announcement.setBreed(request.breed());
        announcement.setColor(request.color());
        announcement.setDistinctiveMarks(request.distinctiveMarks());
        announcement.setEventDate(request.eventDate());
        announcement.setLatitude(request.latitude());
        announcement.setLongitude(request.longitude());
        announcement.setArea(request.area());
        announcement.setContactName(request.contactName());
        announcement.setContactPhone(request.contactPhone());
        announcement.setReward(request.reward());
    }

    private AnnouncementResponse toResponse(Announcement announcement, List<PhotoMetadata> photos) {
        return new AnnouncementResponse(
                announcement.getId(),
                announcement.getOwner().getId(),
                announcement.getType(),
                announcement.getSpecies(),
                announcement.getPetName(),
                announcement.getBreed(),
                announcement.getColor(),
                announcement.getDistinctiveMarks(),
                ApiTime.toSeconds(announcement.getEventDate()),
                announcement.getLatitude(),
                announcement.getLongitude(),
                announcement.getArea(),
                announcement.getContactName(),
                announcement.getContactPhone(),
                toRewardInt(announcement.getReward()),
                announcement.getStatus(),
                ApiTime.toSeconds(announcement.getBoostedUntil()),
                ApiTime.toSeconds(announcement.getCreatedAt()),
                photos.stream()
                        .map(photo -> new PhotoResponse(
                                photo.id(),
                                photo.announcementId(),
                                photo.contentType(),
                                photo.fileSize(),
                                photo.originalFileName(),
                                photo.isMain(),
                                PhotoResponse.urlFor(photo.id()),
                                ApiTime.toSeconds(photo.uploadedAt())))
                        .toList()
        );
    }

    private Announcement findAnnouncement(Long id) {
        return announcementRepository.findById(id)
                .orElseThrow(() -> new AnnouncementNotFoundException(id));
    }

    private AnnouncementSummaryResponse toSummaryResponse(Announcement announcement, Double distanceKm,
                                                          List<PhotoMetadata> photos) {
        return new AnnouncementSummaryResponse(
                announcement.getId(),
                announcement.getType(),
                announcement.getPetName(),
                announcement.getSpecies(),
                announcement.getArea(),
                announcement.getLatitude(),
                announcement.getLongitude(),
                distanceKm,
                ApiTime.toSeconds(announcement.getEventDate()),
                announcement.getStatus(),
                ApiTime.toSeconds(announcement.getBoostedUntil()),
                toRewardInt(announcement.getReward()),
                photos.stream()
                        .map(photo -> new AnnouncementSummaryResponse.PhotoSummary(
                                photo.id(), PhotoResponse.urlFor(photo.id()), photo.isMain()))
                        .toList()
        );
    }

    private static Integer toRewardInt(BigDecimal reward) {
        return reward == null ? null : reward.intValue();
    }
}
