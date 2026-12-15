package com.ninelives.safepaws.dto;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ChangePasswordRequestTest {

    @Test
    void toStringNeverShowsThePasswords() {
        assertThat(new ChangePasswordRequest("SafePaws1!", "NewPaws2?").toString())
                .doesNotContain("SafePaws1!", "NewPaws2?");
    }
}
