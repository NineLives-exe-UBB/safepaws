package com.ninelives.safepaws.service;

import com.ninelives.safepaws.TestcontainersConfiguration;
import com.ninelives.safepaws.config.PasswordConfig;
import com.ninelives.safepaws.dto.AnnouncementSummaryResponse;
import com.ninelives.safepaws.dto.ChangePasswordRequest;
import com.ninelives.safepaws.dto.UpdateProfileRequest;
import com.ninelives.safepaws.model.AnnouncementStatus;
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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The profile against the real users and announcement tables, with the real BCrypt encoder.
 * Rolled back after each test.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import({TestcontainersConfiguration.class, UserService.class, CurrentUserService.class, PasswordConfig.class,
        AnnouncementService.class})
class UserServiceIntegrationTest {

    @Autowired
    private UserService userService;

    @Autowired
    private AnnouncementService announcementService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private NotificationService notificationService;

    private Long mihai;

    @BeforeEach
    void logInAsMihai() {
        mihai = userRepository.findByEmail("mihai@safepaws.dev").orElseThrow().getId();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(mihai, null, List.of()));
    }

    @AfterEach
    void logOut() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void meHasTheCreationTime() {
        var me = userService.me();

        assertThat(me.email()).isEqualTo("mihai@safepaws.dev");
        assertThat(me.displayName()).isEqualTo("Mihai Rus");
        assertThat(me.createdAt()).isBefore(LocalDateTime.now().plusSeconds(1));
        assertThat(me.createdAt().getNano()).isZero();
    }

    @Test
    void theNewDisplayNameIsSaved() {
        userService.updateDisplayName(new UpdateProfileRequest(" Mihai R. "));
        userRepository.flush();

        assertThat(jdbcTemplate.queryForObject("SELECT display_name FROM users WHERE id = ?", String.class, mihai))
                .isEqualTo("Mihai R.");
    }

    @Test
    void afterChangingThePasswordOnlyTheNewOneMatches() {
        userService.changePassword(new ChangePasswordRequest("SafePaws1!", "NewPaws2?"));
        userRepository.flush();

        String hash = jdbcTemplate.queryForObject("SELECT password_hash FROM users WHERE id = ?", String.class, mihai);
        assertThat(hash).startsWith("$2a$10$").doesNotContain("NewPaws2?");
        assertThat(passwordEncoder.matches("NewPaws2?", hash)).isTrue();
        assertThat(passwordEncoder.matches("SafePaws1!", hash)).isFalse();
    }

    @Test
    void myAnnouncementsAreOnlyMineActiveAndResolvedNewestEventFirst() {
        List<AnnouncementSummaryResponse> mine = announcementService.findMine();

        Long expected = jdbcTemplate.queryForObject(
                "SELECT count(*) FROM announcement WHERE owner_id = ?", Long.class, mihai);
        assertThat(mine).hasSize(expected.intValue()).isNotEmpty();
        // Rocky (V10) is Mihai's and resolved
        assertThat(mine).extracting(AnnouncementSummaryResponse::status).contains(AnnouncementStatus.RESOLVED);
        assertThat(mine).extracting(AnnouncementSummaryResponse::status).contains(AnnouncementStatus.ACTIVE);
        assertThat(mine).extracting(AnnouncementSummaryResponse::eventDate)
                .isSortedAccordingTo((a, b) -> b.compareTo(a));
        assertThat(mine).allSatisfy(a -> assertThat(jdbcTemplate.queryForObject(
                "SELECT owner_id FROM announcement WHERE id = ?", Long.class, a.id())).isEqualTo(mihai));
    }
}
