package com.ninelives.safepaws.dto;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class LoginRequestTest {

    @Test
    void theEmailIsTrimmedAndLowercased() {
        LoginRequest request = new LoginRequest("  Ana@SafePaws.dev ", "SafePaws1!");

        assertThat(request.email()).isEqualTo("ana@safepaws.dev");
    }

    @Test
    void noEmailStaysNoEmail() {
        assertThat(new LoginRequest(null, "SafePaws1!").email()).isNull();
    }

    @Test
    void thePasswordIsNeverPrinted() {
        LoginRequest request = new LoginRequest("ana@safepaws.dev", "SafePaws1!");

        assertThat(request.toString()).doesNotContain("SafePaws1!");
    }
}
