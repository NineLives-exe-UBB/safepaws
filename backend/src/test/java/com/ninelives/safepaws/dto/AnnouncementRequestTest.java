package com.ninelives.safepaws.dto;

import com.ninelives.safepaws.model.AnnouncementType;
import com.ninelives.safepaws.model.Species;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class AnnouncementRequestTest {

    private static final LocalDateTime EVENT_DATE = LocalDateTime.of(2026, 11, 20, 21, 0);

    private static AnnouncementRequest request(String petName, String breed, String area,
                                               String contactName, String contactPhone) {
        return new AnnouncementRequest(AnnouncementType.LOST, Species.CAT, petName, breed, null, null,
                EVENT_DATE, null, null, area, contactName, contactPhone, null);
    }

    @Test
    void spacesAroundTheTextsAreRemoved() {
        AnnouncementRequest request = request(" Mira ", " European ", " Mănăștur, Cluj-Napoca ",
                " Ana Pop ", " 0700000123 ");

        assertThat(request.petName()).isEqualTo("Mira");
        assertThat(request.breed()).isEqualTo("European");
        assertThat(request.area()).isEqualTo("Mănăștur, Cluj-Napoca");
        assertThat(request.contactName()).isEqualTo("Ana Pop");
        assertThat(request.contactPhone()).isEqualTo("0700000123");
    }

    @Test
    void emptyOptionalFieldsBecomeNotFilledIn() {
        AnnouncementRequest request = request("", "   ", "Mănăștur", "Ana Pop", "  ");

        assertThat(request.petName()).isNull();
        assertThat(request.breed()).isNull();
        assertThat(request.contactPhone()).isNull();
    }

    @Test
    void emptyRequiredFieldsStayEmptySoValidationRejectsThem() {
        AnnouncementRequest request = request(null, null, "   ", "   ", null);

        assertThat(request.area()).isEmpty();
        assertThat(request.contactName()).isEmpty();
    }
}
