package com.lumi.assistant.web;

import com.lumi.assistant.common.ConflictException;
import com.lumi.assistant.config.CorsProperties;
import com.lumi.assistant.config.SecurityConfig;
import com.lumi.assistant.dto.auth.AuthResponse;
import com.lumi.assistant.dto.user.UserResponse;
import com.lumi.assistant.security.CustomUserDetailsService;
import com.lumi.assistant.security.JwtAuthenticationFilter;
import com.lumi.assistant.security.JwtService;
import com.lumi.assistant.security.RestAccessDeniedHandler;
import com.lumi.assistant.security.RestAuthenticationEntryPoint;
import com.lumi.assistant.service.InvalidPasswordResetTokenException;
import com.lumi.assistant.service.PasswordResetService;
import com.lumi.assistant.service.auth.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, CorsProperties.class,
        JwtAuthenticationFilter.class,
        RestAuthenticationEntryPoint.class, RestAccessDeniedHandler.class,
        com.lumi.assistant.security.RateLimitFilter.class,
        com.lumi.assistant.config.RateLimitProperties.class})
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AuthService authService;

    @MockBean
    private PasswordResetService passwordResetService;

    @MockBean
    private JwtService jwtService;

    @MockBean
    private CustomUserDetailsService userDetailsService;

    private static AuthResponse sampleAuth() {
        UserResponse u = new UserResponse();
        return new AuthResponse("token", 3600, u);
    }

    @Test
    void registerReturns201WithToken() throws Exception {
        when(authService.register(any(), any())).thenReturn(sampleAuth());
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Alice\",\"email\":\"alice@example.com\","
                                + "\"password\":\"Password1\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.accessToken").value("token"));
    }

    @Test
    void registerWithInvalidBodyReturns400() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"A\",\"email\":\"not-an-email\",\"password\":\"short\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_ERROR"));
        verify(authService, never()).register(any(), any());
    }

    @Test
    void registerDuplicateEmailReturns409() throws Exception {
        when(authService.register(any(), any()))
                .thenThrow(new ConflictException("An account with this email already exists"));
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Alice\",\"email\":\"alice@example.com\","
                                + "\"password\":\"Password1\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("CONFLICT"));
    }

    @Test
    void loginReturns200WithToken() throws Exception {
        when(authService.login(any(), any())).thenReturn(sampleAuth());
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"alice@example.com\",\"password\":\"Password1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken").value("token"));
    }

    @Test
    void loginWithBadCredentialsReturns400() throws Exception {
        when(authService.login(any(), any()))
                .thenThrow(new IllegalArgumentException("Invalid email or password"));
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"alice@example.com\",\"password\":\"WrongPass1\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("BAD_REQUEST"));
    }

    @Test
    void forgotPasswordReturnsSameResponseForExistingAndUnknownEmail() throws Exception {
        when(passwordResetService.isMailConfigured()).thenReturn(true);
        when(passwordResetService.requestReset(anyString())).thenReturn(true, false);

        String body = "{\"email\":\"alice@example.com\"}";
        String body2 = "{\"email\":\"nobody@example.com\"}";

        String r1 = mockMvc.perform(post("/api/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andReturn().getResponse().getContentAsString();

        String r2 = mockMvc.perform(post("/api/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON).content(body2))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        // Same message regardless of whether the account exists.
        org.junit.jupiter.api.Assertions.assertEquals(
                r1.replaceAll("\"timestamp\":\"[^\"]+\"", ""),
                r2.replaceAll("\"timestamp\":\"[^\"]+\"", ""));
    }

    @Test
    void forgotPasswordDoesNotClaimEmailSentWhenMailNotConfigured() throws Exception {
        when(passwordResetService.isMailConfigured()).thenReturn(false);
        mockMvc.perform(post("/api/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"alice@example.com\"}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.errorCode").value("MAIL_NOT_CONFIGURED"));
        verify(passwordResetService, never()).requestReset(anyString());
    }

    @Test
    void resetPasswordWithInvalidTokenReturns400() throws Exception {
        doThrow(new InvalidPasswordResetTokenException())
                .when(passwordResetService).resetPassword(anyString(), anyString());
        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"bad\",\"newPassword\":\"NewPass123\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_RESET_TOKEN"));
    }

    @Test
    void resetPasswordWithWeakPasswordFailsValidation() throws Exception {
        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"good\",\"newPassword\":\"short\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_ERROR"));
        verify(passwordResetService, never()).resetPassword(anyString(), anyString());
    }

    @Test
    void resetPasswordWithValidTokenReturns200() throws Exception {
        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"good\",\"newPassword\":\"NewPass123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }
}
