package com.ninelives.safepaws.dto;

import com.ninelives.safepaws.validation.WholeNumber;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

/**
 * Body for PUT /notifications/area.
 */
public record NotificationAreaRequest(

        @NotNull(message = "Latitude is required")
        @DecimalMin(value = "-90.0", message = "Latitude must be between -90 and 90")
        @DecimalMax(value = "90.0", message = "Latitude must be between -90 and 90")
        Double latitude,

        @NotNull(message = "Longitude is required")
        @DecimalMin(value = "-180.0", message = "Longitude must be between -180 and 180")
        @DecimalMax(value = "180.0", message = "Longitude must be between -180 and 180")
        Double longitude,

        // a Double, so 2.5 reaches the validation instead of being cut to 2 while reading the JSON
        @NotNull(message = "Radius is required")
        @DecimalMin(value = "1", message = "Radius must be between 1 and 20 km")
        @DecimalMax(value = "20", message = "Radius must be between 1 and 20 km")
        @WholeNumber(message = "Radius must be a whole number of km")
        Double radiusKm
) {
}
