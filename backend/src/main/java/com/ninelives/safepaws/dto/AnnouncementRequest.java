package com.ninelives.safepaws.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ninelives.safepaws.model.AnnouncementType;
import com.ninelives.safepaws.model.Species;
import com.ninelives.safepaws.validation.CoordinateRules;
import com.ninelives.safepaws.validation.WholeNumber;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Body of POST and PUT /announcements. Texts are trimmed, and an empty optional field is saved as
 * not filled in.
 */
public record AnnouncementRequest(

        @NotNull(message = "Type is required")
        AnnouncementType type,

        @NotNull(message = "Species is required")
        Species species,

        @Size(max = 50, message = "Pet name must be at most 50 characters")
        String petName,

        @Size(max = 100, message = "Breed must be at most 100 characters")
        String breed,

        @Size(max = 100, message = "Color must be at most 100 characters")
        String color,

        @Size(max = 500, message = "Distinctive marks must be at most 500 characters")
        String distinctiveMarks,

        @NotNull(message = "Event date is required")
        @PastOrPresent(message = "Event date cannot be in the future")
        LocalDateTime eventDate,

        @DecimalMin(value = CoordinateRules.MIN_LATITUDE, message = CoordinateRules.LATITUDE_RANGE_MESSAGE)
        @DecimalMax(value = CoordinateRules.MAX_LATITUDE, message = CoordinateRules.LATITUDE_RANGE_MESSAGE)
        Double latitude,

        @DecimalMin(value = CoordinateRules.MIN_LONGITUDE, message = CoordinateRules.LONGITUDE_RANGE_MESSAGE)
        @DecimalMax(value = CoordinateRules.MAX_LONGITUDE, message = CoordinateRules.LONGITUDE_RANGE_MESSAGE)
        Double longitude,

        @NotBlank(message = "Area is required")
        @Size(max = 150, message = "Area must be at most 150 characters")
        String area,

        @NotBlank(message = "Contact name is required")
        @Size(max = 100, message = "Contact name must be at most 100 characters")
        String contactName,

        // optional since V9: people can be reached through messages instead
        @Size(max = 20, message = "Contact phone must be at most 20 characters")
        @Pattern(regexp = "^(\\+?[0-9]{7,15})?$", message = "Contact phone must be a valid phone number")
        String contactPhone,

        // optional since V10: whole number of lei from 1 to 10000, only for LOST announcements
        @DecimalMin(value = "1", message = "Reward must be between 1 and 10000 lei")
        @DecimalMax(value = "10000", message = "Reward must be between 1 and 10000 lei")
        @WholeNumber(message = "Reward must be a whole number")
        BigDecimal reward
) {
    public AnnouncementRequest {
        // spaces around a text are not part of it, and an empty optional field means "not filled in";
        // an empty phone means "no phone", stored and returned as null
        petName = blankToNull(petName);
        breed = blankToNull(breed);
        color = blankToNull(color);
        distinctiveMarks = blankToNull(distinctiveMarks);
        area = area == null ? null : area.strip();
        contactName = contactName == null ? null : contactName.strip();
        contactPhone = blankToNull(contactPhone);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    /**
     * A map pin needs both coordinates, so they are sent together or not at all.
     */
    @JsonIgnore
    @AssertTrue(message = CoordinateRules.TOGETHER_MESSAGE)
    public boolean isCoordinates() {
        return (latitude == null) == (longitude == null);
    }

    /**
     * A reward is only allowed on LOST announcements.
     */
    @JsonIgnore
    @AssertTrue(message = "Reward can only be set for lost announcements")
    public boolean isRewardAllowed() {
        return reward == null || type != AnnouncementType.FOUND;
    }
}
