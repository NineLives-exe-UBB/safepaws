package com.ninelives.safepaws.model;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RomanianCountiesTest {

    @Test
    void thereAre41CountiesAndBucharest() {
        assertThat(RomanianCounties.ALL).hasSize(42).doesNotHaveDuplicates().contains("București");
    }

    @Test
    void theOfficialSpellingIsReturnedForAnyCaseOrDiacritics() {
        assertThat(RomanianCounties.officialName("iasi")).contains("Iași");
        assertThat(RomanianCounties.officialName("  BISTRITA-NASAUD ")).contains("Bistrița-Năsăud");
        // old spelling with cedilla
        assertThat(RomanianCounties.officialName("Constanţa")).contains("Constanța");
        assertThat(RomanianCounties.officialName("satu mare")).contains("Satu Mare");
    }

    @Test
    void aCityOrNothingIsNotACounty() {
        assertThat(RomanianCounties.officialName("Cluj-Napoca")).isEmpty();
        assertThat(RomanianCounties.officialName(null)).isEmpty();
        assertThat(RomanianCounties.officialName("")).isEmpty();
    }
}
