package com.ninelives.safepaws.dto;

/**
 * Public platform statistics returned by GET /api/stats.
 */
public record StatsResponse(
        long reunited,
        long activeLost,
        long activeFound,
        long sightings,
        long users
) {
}
