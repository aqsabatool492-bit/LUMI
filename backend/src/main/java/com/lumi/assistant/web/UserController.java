package com.lumi.assistant.web;

import com.lumi.assistant.common.ApiResponse;
import com.lumi.assistant.dto.auth.ChangePasswordRequest;
import com.lumi.assistant.dto.user.UpdateProfileRequest;
import com.lumi.assistant.dto.user.UserResponse;
import com.lumi.assistant.service.UserProfileService;
import com.lumi.assistant.service.auth.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Authenticated user's own profile and password.
 *
 * <p>The user id always comes from the JWT principal — never from the request
 * body — so a caller can only read or change their own profile.</p>
 */
@RestController
@RequestMapping("/api/users/me")
@Tag(name = "User", description = "Own profile and password")
public class UserController {

    private final UserProfileService userProfileService;
    private final AuthService authService;

    public UserController(UserProfileService userProfileService, AuthService authService) {
        this.userProfileService = userProfileService;
        this.authService = authService;
    }

    @Operation(summary = "Get the authenticated user's profile")
    @GetMapping
    public ResponseEntity<ApiResponse<UserResponse>> me() {
        return ResponseEntity.ok(ApiResponse.ok(userProfileService.getProfile(CurrentUser.id())));
    }

    @Operation(summary = "Update the authenticated user's profile")
    @PutMapping
    public ResponseEntity<ApiResponse<UserResponse>> update(
            @Valid @RequestBody UpdateProfileRequest request, HttpServletRequest http) {
        UserResponse updated = userProfileService.updateProfile(
                CurrentUser.id(), request, CurrentUser.actor(http));
        return ResponseEntity.ok(ApiResponse.ok("Profile updated", updated));
    }

    @Operation(summary = "Change the authenticated user's password")
    @PostMapping("/change-password")
    public ResponseEntity<ApiResponse<Void>> changePassword(
            @Valid @RequestBody ChangePasswordRequest request, HttpServletRequest http) {
        authService.changePassword(CurrentUser.id(), request, CurrentUser.actor(http));
        return ResponseEntity.ok(ApiResponse.ok("Password changed", null));
    }
}
