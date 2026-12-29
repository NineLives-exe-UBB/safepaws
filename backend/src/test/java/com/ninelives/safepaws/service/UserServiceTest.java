package com.ninelives.safepaws.service;

import com.ninelives.safepaws.dto.ChangePasswordRequest;
import com.ninelives.safepaws.dto.UpdateProfileRequest;
import com.ninelives.safepaws.dto.UserProfileResponse;
import com.ninelives.safepaws.exception.InvalidRequestException;
import com.ninelives.safepaws.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;

import static com.ninelives.safepaws.support.TestEntities.withCreatedAt;
import static com.ninelives.safepaws.support.TestEntities.withId;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private CurrentUserService currentUserService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    private User ana;

    @BeforeEach
    void loggedInAsAna() {
        ana = new User("ana@safepaws.dev", "old-hash", "Ana Pop");
        withId(ana, 1L);
        withCreatedAt(ana, LocalDateTime.of(2026, 11, 1, 10, 0, 0, 123_000_000));
        when(currentUserService.currentUser()).thenReturn(ana);
    }

    @Test
    void updateDisplayNameSavesTheTrimmedName() {
        UserProfileResponse response = userService.updateDisplayName(new UpdateProfileRequest("  Ana Maria  "));

        assertThat(response.displayName()).isEqualTo("Ana Maria");
        assertThat(ana.getDisplayName()).isEqualTo("Ana Maria");
    }

    @Test
    void changePasswordSavesOnlyTheNewHash() {
        when(passwordEncoder.matches("SafePaws1!", "old-hash")).thenReturn(true);
        when(passwordEncoder.encode("NewPaws2?")).thenReturn("new-hash");

        userService.changePassword(new ChangePasswordRequest("SafePaws1!", "NewPaws2?"));

        assertThat(ana.getPasswordHash()).isEqualTo("new-hash");
    }

    @Test
    void aWrongCurrentPasswordIs400AndChangesNothing() {
        when(passwordEncoder.matches("Wrong1!", "old-hash")).thenReturn(false);

        assertThatThrownBy(() -> userService.changePassword(new ChangePasswordRequest("Wrong1!", "NewPaws2?")))
                .isInstanceOfSatisfying(InvalidRequestException.class, ex -> assertThat(ex.getFieldErrors())
                        .singleElement()
                        .satisfies(error -> {
                            assertThat(error.field()).isEqualTo("currentPassword");
                            assertThat(error.message()).isEqualTo("Current password is incorrect");
                        }));
        assertThat(ana.getPasswordHash()).isEqualTo("old-hash");
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void theSamePasswordAgainIs400() {
        when(passwordEncoder.matches("SafePaws1!", "old-hash")).thenReturn(true);

        assertThatThrownBy(() -> userService.changePassword(new ChangePasswordRequest("SafePaws1!", "SafePaws1!")))
                .isInstanceOfSatisfying(InvalidRequestException.class, ex -> assertThat(ex.getFieldErrors())
                        .singleElement()
                        .satisfies(error -> {
                            assertThat(error.field()).isEqualTo("newPassword");
                            assertThat(error.message())
                                    .isEqualTo("New password must be different from the current password");
                        }));
        assertThat(ana.getPasswordHash()).isEqualTo("old-hash");
    }
}
