package com.ninelives.safepaws.dto;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class ApiTimeTest {

    @Test
    void fractionsOfASecondAreDropped() {
        LocalDateTime time = LocalDateTime.of(2026, 12, 4, 13, 20, 15, 123_456_789);

        assertThat(ApiTime.toSeconds(time)).isEqualTo(LocalDateTime.of(2026, 12, 4, 13, 20, 15));
    }

    @Test
    void noTimeStaysNoTime() {
        assertThat(ApiTime.toSeconds(null)).isNull();
    }
}
