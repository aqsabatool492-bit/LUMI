package com.lumi.assistant.web;

import com.lumi.assistant.common.ApiResponse;
import com.lumi.assistant.dto.auth.AuthResponse;
import com.lumi.assistant.dto.auth.ForgotPasswordRequest;
import com.lumi.assistant.dto.auth.LoginRequest;
import com.lumi.assistant.dto.auth.RegisterRequest;
import com.lumi.assistant.dto.auth.ResetPasswordRequest;
import com.lumi.assistant.service.PasswordResetService;
import com.lumi.assistant.service.audit.AuditActor;
import com.lumi.assistant.service.auth.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Authentication endpoints.
 *
 * <p>All endpoints here are public (see SecurityConfig: /api/auth/** is
 * permitAll). Registration and login return a JWT; the forgot-password response
 * is identical whether or not the email exists.</p>
 */
@RestController
@RequestMapping("/api/auth")
@Tag(name = "Auth", description = "Registration, login and password reset")
public class AuthController {

    private static final String GENERIC_FORGOT_MESSAGE =
            "If an account exists for that email, a password reset link has been sent.";

    private final AuthService authService;
    private final PasswordResetService passwordResetService;

    public AuthController(AuthService authService, PasswordResetService passwordResetService) {
        this.authService = authService;
        this.passwordResetService = passwordResetService;
    }

    @Operation(summary = "Register a new account")
    @PostMapping("/register")
    public ResponseEntity<ApiResponse<AuthResponse>> register(
            @Valid @RequestBody RegisterRequest request, HttpServletRequest http) {
        AuditActor actor = new AuditActor(null, request.getEmail(), clientIp(http),
                http.getHeader("User-Agent"));
        AuthResponse response = authService.register(request, actor);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Account created", response));
    }

    @Operation(summary = "Log in and obtain a JWT")
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(
            @Valid @RequestBody LoginRequest request, HttpServletRequest http) {
        AuditActor actor = new AuditActor(null, request.getEmail(), clientIp(http),
                http.getHeader("User-Agent"));
        AuthResponse response = authService.login(request, actor);
        return ResponseEntity.ok(ApiResponse.ok("Logged in", response));
    }

    @Operation(summary = "Request a password reset link")
    @PostMapping("/forgot-password")
    public ResponseEntity<ApiResponse<Void>> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request) {
        if (!passwordResetService.isMailConfigured()) {
            // Never claim an email was sent when no mail transport exists.
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(ApiResponse.error(
                            "Password reset is not available: email delivery is not configured.",
                            "MAIL_NOT_CONFIGURED"));
        }
        passwordResetService.requestReset(request.getEmail());
        // Same response whether the email exists or not.
        return ResponseEntity.ok(ApiResponse.ok(GENERIC_FORGOT_MESSAGE, null));
    }

    @Operation(summary = "Reset password using a reset token")
    @PostMapping("/reset-password")
    public ResponseEntity<ApiResponse<Void>> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request) {
        passwordResetService.resetPassword(request.getToken(), request.getNewPassword());
        return ResponseEntity.ok(ApiResponse.ok("Password has been reset", null));
    }

    private static String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            int comma = forwarded.indexOf(',');
            return (comma > 0 ? forwarded.substring(0, comma) : forwarded).trim();
        }
        return request.getRemoteAddr();
    }
}
