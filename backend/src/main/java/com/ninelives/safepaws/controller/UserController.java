package com.ninelives.safepaws.controller;

import com.ninelives.safepaws.dto.AnnouncementSummaryResponse;
import com.ninelives.safepaws.dto.ChangePasswordRequest;
import com.ninelives.safepaws.dto.UpdateProfileRequest;
import com.ninelives.safepaws.dto.UserProfileResponse;
import com.ninelives.safepaws.service.AnnouncementService;
import com.ninelives.safepaws.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * The logged-in user's profile. Every endpoint needs a token.
 */
@RestController
@RequestMapping("/api/users/me")
public class UserController {

    private final UserService userService;
    private final AnnouncementService announcementService;

    public UserController(UserService userService, AnnouncementService announcementService) {
        this.userService = userService;
        this.announcementService = announcementService;
    }

    @GetMapping
    public UserProfileResponse me() {
        return userService.me();
    }

    @PutMapping
    public UserProfileResponse updateProfile(@Valid @RequestBody UpdateProfileRequest request) {
        return userService.updateDisplayName(request);
    }

    @PutMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(request);
    }

    @GetMapping("/announcements")
    public List<AnnouncementSummaryResponse> myAnnouncements() {
        return announcementService.findMine();
    }
}
