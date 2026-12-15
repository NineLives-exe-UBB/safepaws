package com.ninelives.safepaws.controller;

import com.ninelives.safepaws.dto.AnnouncementSummaryResponse;
import com.ninelives.safepaws.dto.ChangePasswordRequest;
import com.ninelives.safepaws.dto.UpdateProfileRequest;
import com.ninelives.safepaws.dto.UserProfileResponse;
import com.ninelives.safepaws.exception.InvalidRequestException;
import com.ninelives.safepaws.model.AnnouncementStatus;
import com.ninelives.safepaws.model.AnnouncementType;
import com.ninelives.safepaws.model.Species;
import com.ninelives.safepaws.service.AnnouncementService;
import com.ninelives.safepaws.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The profile endpoints with the real security config (TestSecurityConfig logs in as user 1).
 */
@WebMvcTest(UserController.class)
@Import(TestSecurityConfig.class)
class UserControllerTest {

    private static final String PASSWORD_RULE =
            "Password must have at least 8 characters, one uppercase letter, one digit and one special character";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private AnnouncementService announcementService;

    private ResultActions putJson(String url, String body) throws Exception {
        return mockMvc.perform(put(url).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void meReturnsTheProfileAndNoPassword() throws Exception {
        when(userService.me()).thenReturn(new UserProfileResponse(1L, "ana@safepaws.dev", "Ana Pop",
                LocalDateTime.of(2026, 11, 1, 10, 0)));

        mockMvc.perform(get("/api/users/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.email").value("ana@safepaws.dev"))
                .andExpect(jsonPath("$.displayName").value("Ana Pop"))
                .andExpect(jsonPath("$.createdAt").value("2026-11-01T10:00:00"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void updateSendsTheTrimmedNameAndReturnsTheUser() throws Exception {
        when(userService.updateDisplayName(any())).thenReturn(new UserProfileResponse(1L, "ana@safepaws.dev",
                "Ana Maria", LocalDateTime.of(2026, 11, 1, 10, 0)));

        putJson("/api/users/me", "{\"displayName\": \"  Ana Maria \"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").value("Ana Maria"));

        verify(userService).updateDisplayName(new UpdateProfileRequest("Ana Maria"));
    }

    @Test
    void aDisplayNameOf1Or51CharactersIs400() throws Exception {
        putJson("/api/users/me", "{\"displayName\": \" A \"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("displayName"))
                .andExpect(jsonPath("$.fieldErrors[0].message").value("Display name must be between 2 and 50 characters"));
        putJson("/api/users/me", "{\"displayName\": \"" + "a".repeat(51) + "\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].message").value("Display name must be between 2 and 50 characters"));

        verify(userService, never()).updateDisplayName(any());
    }

    @Test
    void aBlankDisplayNameOnlyGetsRequired() throws Exception {
        putJson("/api/users/me", "{\"displayName\": \"   \"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors", hasSize(1)))
                .andExpect(jsonPath("$.fieldErrors[0].message").value("Display name is required"));
    }

    @Test
    void changingThePasswordReturns204WithoutABody() throws Exception {
        putJson("/api/users/me/password", "{\"currentPassword\": \"SafePaws1!\", \"newPassword\": \"NewPaws2?\"}")
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(userService).changePassword(new ChangePasswordRequest("SafePaws1!", "NewPaws2?"));
    }

    @Test
    void missingPasswordsAre400() throws Exception {
        putJson("/api/users/me/password", "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors", hasSize(2)))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("currentPassword"))
                .andExpect(jsonPath("$.fieldErrors[0].message").value("Current password is required"))
                .andExpect(jsonPath("$.fieldErrors[1].field").value("newPassword"))
                .andExpect(jsonPath("$.fieldErrors[1].message").value("New password is required"));
    }

    @Test
    void theNewPasswordFollowsTheRegisterRules() throws Exception {
        for (String weak : new String[]{"Short1!", "newpaws2?", "NewPaws!?", "NewPaws22"}) {
            putJson("/api/users/me/password", "{\"currentPassword\": \"SafePaws1!\", \"newPassword\": \"" + weak + "\"}")
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors[0].field").value("newPassword"))
                    .andExpect(jsonPath("$.fieldErrors[0].message").value(PASSWORD_RULE));
        }
        putJson("/api/users/me/password",
                "{\"currentPassword\": \"SafePaws1!\", \"newPassword\": \"N1!" + "a".repeat(70) + "\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].message").value("Password must be at most 72 characters"));

        verify(userService, never()).changePassword(any());
    }

    @Test
    void aWrongCurrentPasswordIs400() throws Exception {
        doThrow(new InvalidRequestException("currentPassword", "Current password is incorrect"))
                .when(userService).changePassword(any());

        putJson("/api/users/me/password", "{\"currentPassword\": \"Wrong1!x\", \"newPassword\": \"NewPaws2?\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Some fields are invalid"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("currentPassword"))
                .andExpect(jsonPath("$.fieldErrors[0].message").value("Current password is incorrect"));
    }

    @Test
    void myAnnouncementsUseTheListFormat() throws Exception {
        when(announcementService.findMine()).thenReturn(List.of(new AnnouncementSummaryResponse(17L,
                AnnouncementType.LOST, "Rocky", Species.DOG, "Fabric, Timișoara", 45.756, 21.249, null,
                LocalDateTime.of(2026, 11, 1, 17, 15), AnnouncementStatus.RESOLVED, null, 400, List.of())));

        mockMvc.perform(get("/api/users/me/announcements"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(17))
                .andExpect(jsonPath("$[0].status").value("RESOLVED"))
                .andExpect(jsonPath("$[0].petName").value("Rocky"))
                .andExpect(jsonPath("$[0].distanceKm").doesNotExist())
                .andExpect(jsonPath("$[0].contactPhone").doesNotExist());
    }

    @Test
    void everyEndpointIs401WithoutAValidToken() throws Exception {
        String invalid = "Bearer not-a-token";

        mockMvc.perform(get("/api/users/me").header(HttpHeaders.AUTHORIZATION, invalid))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Authentication is required"));
        mockMvc.perform(put("/api/users/me").header(HttpHeaders.AUTHORIZATION, invalid)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"displayName\": \"Ana\"}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(put("/api/users/me/password").header(HttpHeaders.AUTHORIZATION, invalid)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/users/me/announcements").header(HttpHeaders.AUTHORIZATION, invalid))
                .andExpect(status().isUnauthorized());

        verify(userService, never()).me();
    }
}
