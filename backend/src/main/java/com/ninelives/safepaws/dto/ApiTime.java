package com.ninelives.safepaws.dto;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * The API shows every time as YYYY-MM-DDTHH:mm:ss, without fractions of a second.
 */
public final class ApiTime {

    private ApiTime() {
    }

    public static LocalDateTime toSeconds(LocalDateTime time) {
        return time == null ? null : time.truncatedTo(ChronoUnit.SECONDS);
    }
}
