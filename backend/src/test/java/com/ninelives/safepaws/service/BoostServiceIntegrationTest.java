package com.ninelives.safepaws.service;

import com.ninelives.safepaws.TestcontainersConfiguration;
import com.ninelives.safepaws.dto.CardDetails;
import com.ninelives.safepaws.model.Announcement;
import com.ninelives.safepaws.model.AnnouncementType;
import com.ninelives.safepaws.model.Species;
import com.ninelives.safepaws.model.User;
import com.ninelives.safepaws.repository.AnnouncementRepository;
import com.ninelives.safepaws.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({
        TestcontainersConfiguration.class,
        DemoPaymentService.class,
        CurrentUserService.class,
        BoostService.class,
        FrontendLinks.class
})
class BoostServiceIntegrationTest {

    private static final String CARD_NUMBER = "4242424242424242";
    private static final BigDecimal PRICE = new BigDecimal("9.99");

    private static final CardDetails CARD = new CardDetails(
            CARD_NUMBER, "SafePaws Demo", 12, 2030, "123"
    );

    @Autowired
    private BoostService boostService;

    @Autowired
    private AnnouncementRepository announcementRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private AnnouncementService announcementService;

    @MockitoBean
    private EmailService emailService;

    private Long announcementId;
    private BigDecimal originalBalance;

    @BeforeEach
    void setUp() {
        originalBalance = cardBalance();

        User owner = userRepository.findByEmail("ana@safepaws.dev")
                .orElseThrow();

        Announcement announcement = new Announcement();
        announcement.setOwner(owner);
        announcement.setType(AnnouncementType.LOST);
        announcement.setSpecies(Species.CAT);
        announcement.setPetName("Boost Test");
        announcement.setEventDate(LocalDateTime.now().minusDays(1));
        announcement.setArea("Cluj-Napoca");
        announcement.setContactName("Test Owner");

        announcementId = announcementRepository
                .saveAndFlush(announcement)
                .getId();

        // Simulate the real owner being logged in
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        owner.getId(), null, List.of()
                )
        );
    }

    @AfterEach
    void cleanUp() {
        SecurityContextHolder.clearContext();

        if (announcementId != null) {
            jdbcTemplate.update(
                    "DELETE FROM payment WHERE announcement_id = ?",
                    announcementId
            );

            jdbcTemplate.update(
                    "DELETE FROM announcement WHERE id = ?",
                    announcementId
            );
        }

        if (originalBalance != null) {
            jdbcTemplate.update(
                    "UPDATE demo_card SET balance = ? WHERE card_number = ?",
                    originalBalance, CARD_NUMBER
            );
        }
    }

    private BigDecimal cardBalance() {
        return jdbcTemplate.queryForObject(
                "SELECT balance FROM demo_card WHERE card_number = ?",
                BigDecimal.class,
                CARD_NUMBER
        );
    }

    private Integer paymentCount() {
        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM payment WHERE announcement_id = ?",
                Integer.class,
                announcementId
        );
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void successfulBoostCommitsEverything() {
        LocalDateTime before = LocalDateTime.now();

        boostService.boost(announcementId, CARD, null);

        LocalDateTime after = LocalDateTime.now();

        // The card was charged
        assertThat(cardBalance())
                .isEqualByComparingTo(originalBalance.subtract(PRICE));

        // One payment record was saved
        assertThat(paymentCount()).isEqualTo(1);

        String last4 = jdbcTemplate.queryForObject(
                "SELECT card_last4 FROM payment WHERE announcement_id = ?",
                String.class,
                announcementId
        );

        BigDecimal amount = jdbcTemplate.queryForObject(
                "SELECT amount FROM payment WHERE announcement_id = ?",
                BigDecimal.class,
                announcementId
        );

        assertThat(last4).isEqualTo("4242");
        assertThat(amount).isEqualByComparingTo(PRICE);

        // The boost was saved for seven days
        LocalDateTime boostedUntil = announcementRepository
                .findById(announcementId)
                .orElseThrow()
                .getBoostedUntil();

        assertThat(boostedUntil).isBetween(
                before.plusDays(7).minusSeconds(1),
                after.plusDays(7).plusSeconds(1)
        );
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void failureAfterPaymentRollsBackEverything() {
        // Simulate a failure after charging and saving the boost
        when(announcementService.findById(announcementId))
                .thenThrow(new IllegalStateException("Simulated failure"));

        assertThatThrownBy(() ->
                boostService.boost(announcementId, CARD, null)
        ).isInstanceOf(IllegalStateException.class);

        // Card balance must be unchanged
        assertThat(cardBalance())
                .isEqualByComparingTo(originalBalance);

        // No payment record must exist
        assertThat(paymentCount()).isZero();

        // The announcement must remain unboosted
        assertThat(announcementRepository
                .findById(announcementId)
                .orElseThrow()
                .getBoostedUntil()).isNull();
    }
}
