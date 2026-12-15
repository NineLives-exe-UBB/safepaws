package com.ninelives.safepaws.service;

import com.ninelives.safepaws.dto.ChangePasswordRequest;
import com.ninelives.safepaws.dto.UpdateProfileRequest;
import com.ninelives.safepaws.dto.UserProfileResponse;
import com.ninelives.safepaws.exception.InvalidRequestException;
import com.ninelives.safepaws.model.User;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The logged-in user's own account. The security config already answers 401 without a token.
 */
@Service
public class UserService {

    private final CurrentUserService currentUserService;
    private final PasswordEncoder passwordEncoder;

    public UserService(CurrentUserService currentUserService, PasswordEncoder passwordEncoder) {
        this.currentUserService = currentUserService;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public UserProfileResponse me() {
        return UserProfileResponse.from(currentUserService.currentUser());
    }

    /**
     * The request already holds the trimmed display name.
     */
    @Transactional
    public UserProfileResponse updateDisplayName(UpdateProfileRequest request) {
        User user = currentUserService.currentUser();
        user.setDisplayName(request.displayName());
        return UserProfileResponse.from(user);
    }

    /**
     * Checks the current password first, then that the new one is different, and saves only its hash.
     */
    @Transactional
    public void changePassword(ChangePasswordRequest request) {
        User user = currentUserService.currentUser();

        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new InvalidRequestException("currentPassword", "Current password is incorrect");
        }
        if (request.newPassword().equals(request.currentPassword())) {
            throw new InvalidRequestException("newPassword",
                    "New password must be different from the current password");
        }

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
    }
}
