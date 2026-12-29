package com.ninelives.safepaws.service;

import com.ninelives.safepaws.exception.ApiException;
import com.ninelives.safepaws.exception.UnauthorizedException;
import com.ninelives.safepaws.model.Announcement;
import com.ninelives.safepaws.model.User;
import com.ninelives.safepaws.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.Optional;

import static com.ninelives.safepaws.support.SecurityTestSupport.logInAs;
import static com.ninelives.safepaws.support.SecurityTestSupport.logOut;
import static com.ninelives.safepaws.support.TestEntities.withId;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CurrentUserServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CurrentUserService currentUserService;

    private static User user(Long id) {
        User user = new User("owner@example.com", "hashed-password", "Test Owner");
        withId(user, id);
        return user;
    }

    private static Announcement announcement(User owner) {
        Announcement announcement = new Announcement();
        announcement.setOwner(owner);
        return announcement;
    }

    @AfterEach
    void clearSecurityContext() {
        logOut();
    }

    @Test
    void currentUserIdReturnsLoggedInUser() {
        logInAs(5L);

        assertThat(currentUserService.currentUserId()).isEqualTo(5L);
    }

    @Test
    void currentUserIdRejectsUnauthenticatedUser() {
        assertThatThrownBy(() -> currentUserService.currentUserId())
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void currentUserReturnsLoggedInUser() {
        User owner = user(5L);
        logInAs(5L);

        when(userRepository.findById(5L)).thenReturn(Optional.of(owner));

        assertThat(currentUserService.currentUser()).isSameAs(owner);
    }

    @Test
    void currentUserRejectsUnknownUser() {
        logInAs(99L);

        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> currentUserService.currentUser())
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void ownerCanModifyOwnAnnouncement() {
        logInAs(5L);
        Announcement announcement = announcement(user(5L));

        assertThatCode(() -> currentUserService.requireOwner(announcement))
                .doesNotThrowAnyException();
    }

    @Test
    void differentUserCannotModifyAnnouncement() {
        logInAs(8L);
        Announcement announcement = announcement(user(5L));

        assertThatThrownBy(() -> currentUserService.requireOwner(announcement))
                .isInstanceOfSatisfying(ApiException.class,
                        exception -> assertThat(exception.getStatus())
                                .isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    void unauthenticatedUserCannotModifyAnnouncement() {
        Announcement announcement = announcement(user(5L));

        assertThatThrownBy(() -> currentUserService.requireOwner(announcement))
                .isInstanceOf(UnauthorizedException.class);
    }
}
