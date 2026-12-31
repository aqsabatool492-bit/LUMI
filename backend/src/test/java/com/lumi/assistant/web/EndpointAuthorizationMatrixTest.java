package com.lumi.assistant.web;

import com.lumi.assistant.config.CorsProperties;
import com.lumi.assistant.config.DialogflowProperties;
import com.lumi.assistant.config.RateLimitProperties;
import com.lumi.assistant.config.SecurityConfig;
import com.lumi.assistant.dialogflow.DialogflowWebhookService;
import com.lumi.assistant.dialogflow.WebhookReplayGuard;
import com.lumi.assistant.security.CustomUserDetailsService;
import com.lumi.assistant.security.JwtAuthenticationFilter;
import com.lumi.assistant.security.JwtService;
import com.lumi.assistant.security.RateLimitFilter;
import com.lumi.assistant.security.RestAccessDeniedHandler;
import com.lumi.assistant.security.RestAuthenticationEntryPoint;
import com.lumi.assistant.service.PasswordResetService;
import com.lumi.assistant.service.UserProfileService;
import com.lumi.assistant.service.analytics.AnalyticsService;
import com.lumi.assistant.service.auth.AuthService;
import com.lumi.assistant.service.conversation.ConversationService;
import com.lumi.assistant.service.feedback.FeedbackService;
import com.lumi.assistant.service.ticket.TicketService;
import com.lumi.assistant.web.admin.AdminAnalyticsController;
import com.lumi.assistant.web.admin.AdminFeedbackController;
import com.lumi.assistant.web.admin.AdminTicketController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Authorization matrix: every /api/admin/** endpoint requires ROLE_ADMIN,
 * every user endpoint requires authentication, and public endpoints stay public.
 */
@WebMvcTest({AdminTicketController.class, AdminFeedbackController.class,
        AdminAnalyticsController.class, TicketController.class,
        FeedbackController.class, ConversationController.class,
        UserController.class, AuthController.class, HealthController.class,
        DialogflowWebhookController.class})
@Import({SecurityConfig.class, CorsProperties.class,
        JwtAuthenticationFilter.class,
        RestAuthenticationEntryPoint.class, RestAccessDeniedHandler.class,
        RateLimitFilter.class, RateLimitProperties.class,
        DialogflowProperties.class, WebhookReplayGuard.class})
class EndpointAuthorizationMatrixTest {

    @Autowired MockMvc mockMvc;

    @MockBean TicketService ticketService;
    @MockBean FeedbackService feedbackService;
    @MockBean AnalyticsService analyticsService;
    @MockBean ConversationService conversationService;
    @MockBean UserProfileService userProfileService;
    @MockBean AuthService authService;
    @MockBean PasswordResetService passwordResetService;
    @MockBean DialogflowWebhookService dialogflowWebhookService;
    @MockBean JwtService jwtService;
    @MockBean CustomUserDetailsService userDetailsService;

    private static final String[] ADMIN_ENDPOINTS = {
            "GET /api/admin/tickets",
            "GET /api/admin/tickets/1",
            "GET /api/admin/tickets/1/replies",
            "PATCH /api/admin/tickets/1/status",
            "PATCH /api/admin/tickets/1/assignee",
            "POST /api/admin/tickets/1/replies",
            "GET /api/admin/feedback",
            "GET /api/admin/feedback/1",
            "POST /api/admin/feedback/1/respond",
            "GET /api/admin/feedback/stats",
            "GET /api/admin/analytics/overview",
            "GET /api/admin/analytics/tickets",
            "GET /api/admin/analytics/conversations",
            "GET /api/admin/audit-logs"
    };

    private static MockHttpServletRequestBuilder request(String spec) {
        String[] parts = spec.split(" ", 2);
        String method = parts[0];
        String path = parts[1];
        MockHttpServletRequestBuilder b = switch (method) {
            case "GET" -> get(path);
            case "POST" -> post(path);
            case "PATCH" -> patch(path);
            case "PUT" -> put(path);
            case "DELETE" -> delete(path);
            default -> throw new IllegalArgumentException(method);
        };
        if (!"GET".equals(method)) {
            b.contentType(MediaType.APPLICATION_JSON).content("{}");
        }
        return b;
    }

    @Test
    void everyAdminEndpointRejectsAnonymous() throws Exception {
        for (String spec : ADMIN_ENDPOINTS) {
            mockMvc.perform(request(spec))
                    .andExpect(status().isUnauthorized());
        }
    }

    @Test
    void everyAdminEndpointRejectsNonAdminUser() throws Exception {
        for (String spec : ADMIN_ENDPOINTS) {
            mockMvc.perform(request(spec).with(TestAuth.user(7L)))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    void userEndpointsRequireAuthentication() throws Exception {
        String[] userEndpoints = {
                "GET /api/tickets",
                "POST /api/tickets",
                "GET /api/tickets/1",
                "GET /api/tickets/1/replies",
                "POST /api/tickets/1/replies",
                "GET /api/feedback",
                "POST /api/feedback",
                "GET /api/feedback/1",
                "GET /api/conversations",
                "POST /api/conversations",
                "GET /api/conversations/1",
                "GET /api/conversations/1/messages",
                "POST /api/conversations/1/messages",
                "DELETE /api/conversations/1",
                "GET /api/users/me",
                "PUT /api/users/me",
                "POST /api/users/me/change-password"
        };
        for (String spec : userEndpoints) {
            mockMvc.perform(request(spec))
                    .andExpect(status().isUnauthorized());
        }
    }

    @Test
    void publicEndpointsRemainPublic() throws Exception {
        mockMvc.perform(get("/api/health")).andExpect(status().isOk());
        // Reaches the controller (not blocked by the JWT filter); the mocked
        // AuthService returns 200, which proves the endpoint is public.
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"a@b.com\",\"password\":\"x\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void webhookIsNotJwtProtectedButRequiresSecret() throws Exception {
        // No JWT, no secret configured -> 503 (not 401 from JWT filter)
        mockMvc.perform(post("/api/dialogflow/webhook")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isServiceUnavailable());
    }
}
