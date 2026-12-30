package com.ninelives.safepaws.validation;

/**
 * The coordinate rules, shared by announcements, sightings, the notification area and the search,
 * so a position is checked the same way everywhere.
 */
public final class CoordinateRules {

    public static final String MIN_LATITUDE = "-90.0";
    public static final String MAX_LATITUDE = "90.0";
    public static final String MIN_LONGITUDE = "-180.0";
    public static final String MAX_LONGITUDE = "180.0";

    public static final String LATITUDE_REQUIRED_MESSAGE = "Latitude is required";
    public static final String LONGITUDE_REQUIRED_MESSAGE = "Longitude is required";
    public static final String LATITUDE_RANGE_MESSAGE = "Latitude must be between -90 and 90";
    public static final String LONGITUDE_RANGE_MESSAGE = "Longitude must be between -180 and 180";
    public static final String TOGETHER_MESSAGE = "Latitude and longitude must be provided together";

    private CoordinateRules() {
    }
}
