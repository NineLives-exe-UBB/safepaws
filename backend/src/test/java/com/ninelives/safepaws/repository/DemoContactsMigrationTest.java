package com.ninelives.safepaws.repository;

import com.ninelives.safepaws.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Checks V11: every demo announcement has its owner as the contact, with one phone per account.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfiguration.class)
class DemoContactsMigrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private long count(String sql, Object... args) {
        return jdbcTemplate.queryForObject(sql, Long.class, args);
    }

    @Test
    void everyDemoAnnouncementHasItsOwnerAsTheContact() {
        assertThat(count("""
                SELECT count(*) FROM announcement a
                JOIN users u ON u.id = a.owner_id
                WHERE a.id BETWEEN 1 AND 22 AND a.contact_name <> u.display_name
                """)).isZero();
    }

    @ParameterizedTest
    @CsvSource({
            "ana@safepaws.dev, 0700000101, 8",
            "mihai@safepaws.dev, 0700000102, 7",
            "elena@safepaws.dev, 0700000103, 7"
    })
    void everyAccountHasOnePhoneOnAllItsDemoAnnouncements(String email, String phone, long owned) {
        String ofTheAccount = "SELECT count(*) FROM announcement a JOIN users u ON u.id = a.owner_id "
                + "WHERE u.email = ? AND a.id BETWEEN 1 AND 22";

        assertThat(count(ofTheAccount, email)).isEqualTo(owned);
        assertThat(count(ofTheAccount + " AND a.contact_phone = ?", email, phone)).isEqualTo(owned);
    }

    @Test
    void noPlaceholderPhoneOfV2AndV3IsLeft() {
        assertThat(count(
                "SELECT count(*) FROM announcement WHERE contact_phone BETWEEN '0700000001' AND '0700000022'"))
                .isZero();
    }
}
