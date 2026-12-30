package com.ninelives.safepaws.dto;

import com.ninelives.safepaws.validation.CoordinateRules;
import com.ninelives.safepaws.validation.WholeNumber;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

/**
 * Body of PUT /notifications/area.
 */
public record NotificationAreaRequest(

        @NotNull(message = CoordinateRules.LATITUDE_REQUIRED_MESSAGE)
        @DecimalMin(value = CoordinateRules.MIN_LATITUDE, message = CoordinateRules.LATITUDE_RANGE_MESSAGE)
        @DecimalMax(value = CoordinateRules.MAX_LATITUDE, message = CoordinateRules.LATITUDE_RANGE_MESSAGE)
        Double latitude,

        @NotNull(message = CoordinateRules.LONGITUDE_REQUIRED_MESSAGE)
        @DecimalMin(value = CoordinateRules.MIN_LONGITUDE, message = CoordinateRules.LONGITUDE_RANGE_MESSAGE)
        @DecimalMax(value = CoordinateRules.MAX_LONGITUDE, message = CoordinateRules.LONGITUDE_RANGE_MESSAGE)
        Double longitude,

        // a Double, so 2.5 reaches the validation instead of being cut to 2 while reading the JSON
        @NotNull(message = "Radius is required")
        @DecimalMin(value = "1", message = "Radius must be between 1 and 20 km")
        @DecimalMax(value = "20", message = "Radius must be between 1 and 20 km")
        @WholeNumber(message = "Radius must be a whole number of km")
        Double radiusKm
) {
}
