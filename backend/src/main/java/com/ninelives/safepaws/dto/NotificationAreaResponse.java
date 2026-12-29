package com.ninelives.safepaws.dto;

import com.ninelives.safepaws.model.User;

/**
 * The notification area of a user, as GET and PUT /notifications/area return it.
 */
public record NotificationAreaResponse(
        Double latitude,
        Double longitude,
        Integer radiusKm
) {
    public static NotificationAreaResponse from(User user) {
        return new NotificationAreaResponse(
                user.getNotifyLatitude(),
                user.getNotifyLongitude(),
                user.getNotifyRadiusKm());
    }
}
