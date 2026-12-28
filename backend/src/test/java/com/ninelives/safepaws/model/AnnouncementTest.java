package com.ninelives.safepaws.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class AnnouncementTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 28, 12, 0);

    private static Announcement announcement(AnnouncementStatus status, LocalDateTime boostedUntil) {
        Announcement announcement = new Announcement();
        announcement.setStatus(status);
        announcement.setBoostedUntil(boostedUntil);
        return announcement;
    }

    @Test
    void anActiveAnnouncementIsBoostedUntilTheBoostEnds() {
        assertThat(announcement(AnnouncementStatus.ACTIVE, NOW.plusDays(1)).isBoostedAt(NOW)).isTrue();
    }

    @Test
    void aBoostThatEndedOrNeverStartedDoesNotCount() {
        assertThat(announcement(AnnouncementStatus.ACTIVE, NOW).isBoostedAt(NOW)).isFalse();
        assertThat(announcement(AnnouncementStatus.ACTIVE, NOW.minusDays(1)).isBoostedAt(NOW)).isFalse();
        assertThat(announcement(AnnouncementStatus.ACTIVE, null).isBoostedAt(NOW)).isFalse();
    }

    @Test
    void aResolvedAnnouncementIsNeverBoosted() {
        assertThat(announcement(AnnouncementStatus.RESOLVED, NOW.plusDays(1)).isBoostedAt(NOW)).isFalse();
    }
}
