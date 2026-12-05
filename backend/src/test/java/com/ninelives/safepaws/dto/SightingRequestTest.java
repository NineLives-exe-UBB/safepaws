package com.ninelives.safepaws.dto;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class SightingRequestTest {
    private static final LocalDateTime SEEN_AT = LocalDateTime.of(2026, 11, 24, 19, 30);

    @Test
    void spacesAroundTheNoteAreRemoved() {
        SightingRequest request = new SightingRequest(46.77, 23.62, SEEN_AT, "  Under a parked car  ");

        assertThat(request.note()).isEqualTo("Under a parked car");
    }

    @Test
    void aNoteOfOnlySpacesBecomesNoNote() {
        SightingRequest request = new SightingRequest(46.77, 23.62, SEEN_AT, "   ");

        assertThat(request.note()).isNull();
    }

    @Test
    void noNoteStaysNoNote() {
        SightingRequest request = new SightingRequest(46.77, 23.62, SEEN_AT, null);

        assertThat(request.note()).isNull();
    }
}
