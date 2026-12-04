package com.ninelives.safepaws.service;

import com.ninelives.safepaws.dto.NotificationAreaRequest;
import com.ninelives.safepaws.dto.NotificationAreaResponse;
import com.ninelives.safepaws.dto.NotificationResponse;
import com.ninelives.safepaws.model.Announcement;
import com.ninelives.safepaws.model.Notification;
import com.ninelives.safepaws.model.User;
import com.ninelives.safepaws.repository.NotificationRepository;
import com.ninelives.safepaws.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

/**
 * The notification area of a user, and the in-app notifications for new announcements inside it
 * (ADR 015). {@link #notifyUsersInArea(Announcement)} is called when an announcement is posted.
 */
@Service
public class NotificationService {

    static final String AREA_NOT_SET = "Notification area is not set";
    static final String NOTIFICATION_NOT_FOUND = "Notification not found with id: ";

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final CurrentUserService currentUserService;

    public NotificationService(NotificationRepository notificationRepository,
                               UserRepository userRepository,
                               CurrentUserService currentUserService) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
        this.currentUserService = currentUserService;
    }

    /**
     * Returns the current user's notification area, or 404 if none is set.
     */
    @Transactional(readOnly = true)
    public NotificationAreaResponse getArea() {
        User user = currentUserService.currentUser();
        if (!user.hasNotifyArea()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, AREA_NOT_SET);
        }
        return toAreaResponse(user);
    }

    /**
     * Saves (or replaces) the current user's notification area.
     */
    @Transactional
    public NotificationAreaResponse saveArea(NotificationAreaRequest request) {
        User user = currentUserService.currentUser();
        user.setNotifyLatitude(request.latitude());
        user.setNotifyLongitude(request.longitude());
        user.setNotifyRadiusKm(request.radiusKm().intValue()); // a whole number, checked by @WholeNumber
        userRepository.save(user);
        return toAreaResponse(user);
    }

    /**
     * Removes the current user's notification area; old notifications stay.
     */
    @Transactional
    public void deleteArea() {
        User user = currentUserService.currentUser();
        user.clearNotifyArea();
        userRepository.save(user);
    }

    /**
     * My last 50 notifications, newest first.
     */
    @Transactional(readOnly = true)
    public List<NotificationResponse> listNotifications() {
        Long userId = currentUserService.currentUserId();
        return notificationRepository.findTop50ByUserIdNewestFirst(userId).stream()
                .map(NotificationResponse::from)
                .toList();
    }

    /**
     * How many of my notifications I have not read.
     */
    @Transactional(readOnly = true)
    public long unreadCount() {
        return notificationRepository.countByUser_IdAndReadAtIsNull(currentUserService.currentUserId());
    }

    /**
     * Marks one notification as read. Returns 404 when it does not exist or belongs to
     * someone else (so nobody can discover which ids exist).
     */
    @Transactional
    public void markAsRead(Long notificationId) {
        Long userId = currentUserService.currentUserId();
        Notification notification = notificationRepository.findByIdAndUserId(notificationId, userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, NOTIFICATION_NOT_FOUND + notificationId));
        if (notification.getReadAt() == null) {
            notification.setReadAt(LocalDateTime.now());
            notificationRepository.save(notification);
        }
    }

    /**
     * Marks all of the current user's unread notifications as read.
     */
    @Transactional
    public void markAllAsRead() {
        Long userId = currentUserService.currentUserId();
        notificationRepository.markAllAsRead(userId, LocalDateTime.now());
    }

    /**
     * Called by AnnouncementService after a new announcement is saved. Creates one notification
     * for every user whose area contains the announcement's location, except the author.
     *
     * <p>An announcement without coordinates triggers no notifications (the location is unknown).
     */
    @Transactional
    public void notifyUsersInArea(Announcement announcement) {
        if (announcement.getLatitude() == null || announcement.getLongitude() == null) {
            return;
        }

        Long authorId = announcement.getOwner().getId();
        double announcementLat = announcement.getLatitude();
        double announcementLng = announcement.getLongitude();

        // only the users with an area set; few enough to check each one here
        for (User candidate : userRepository.findAllWithNotifyArea()) {
            if (candidate.getId().equals(authorId)) {
                continue; // no notification for your own announcement
            }
            double distanceKm = GeoDistance.km(
                    candidate.getNotifyLatitude(), candidate.getNotifyLongitude(),
                    announcementLat, announcementLng);
            // existsBy avoids breaking uq_notification_user_announcement if this runs twice
            if (distanceKm <= candidate.getNotifyRadiusKm()
                    && !notificationRepository.existsByUser_IdAndAnnouncement_Id(
                    candidate.getId(), announcement.getId())) {
                notificationRepository.save(new Notification(candidate, announcement));
            }
        }
    }

    private static NotificationAreaResponse toAreaResponse(User user) {
        return new NotificationAreaResponse(
                user.getNotifyLatitude(),
                user.getNotifyLongitude(),
                user.getNotifyRadiusKm());
    }
}
