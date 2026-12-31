package com.lumi.assistant.web;

import com.lumi.assistant.config.CorsProperties;
import com.lumi.assistant.config.SecurityConfig;
import com.lumi.assistant.dto.analytics.OverviewResponse;
import com.lumi.assistant.dto.common.PageResponse;
import com.lumi.assistant.dto.feedback.FeedbackResponse;
import com.lumi.assistant.dto.feedback.FeedbackStatsResponse;
import com.lumi.assistant.dto.ticket.TicketResponse;
import com.lumi.assistant.security.CustomUserDetailsService;
import com.lumi.assistant.security.JwtAuthenticationFilter;
import com.lumi.assistant.security.JwtService;
import com.lumi.assistant.security.RestAccessDeniedHandler;
import com.lumi.assistant.security.RestAuthenticationEntryPoint;
import com.lumi.assistant.service.analytics.AnalyticsService;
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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({AdminTicketController.class, AdminFeedbackController.class,
        AdminAnalyticsController.class})
@Import({SecurityConfig.class, CorsProperties.class,
        JwtAuthenticationFilter.class,
        RestAuthenticationEntryPoint.class, RestAccessDeniedHandler.class,
        com.lumi.assistant.security.RateLimitFilter.class,
        com.lumi.assistant.config.RateLimitProperties.class})
class AdminControllersTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private TicketService ticketService;

    @MockBean
    private FeedbackService feedbackService;

    @MockBean
    private AnalyticsService analyticsService;

    @MockBean
    private JwtService jwtService;

    @MockBean
    private CustomUserDetailsService userDetailsService;

    @Test
    void adminTicketSearchRequiresAdminRole() throws Exception {
        mockMvc.perform(get("/api/admin/tickets").with(TestAuth.user(7L)))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminTicketSearchWorksForAdmin() throws Exception {
        Page<TicketResponse> page = new PageImpl<>(List.of(new TicketResponse()));
        when(ticketService.searchTickets(any(), any(), any(), anyInt(), anyInt()))
                .thenReturn(PageResponse.of(page, x -> x));
        mockMvc.perform(get("/api/admin/tickets").with(TestAuth.admin(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1));
    }

    @Test
    void adminStatusUpdateReturns200() throws Exception {
        when(ticketService.updateStatus(eq(5L), any(), any())).thenReturn(new TicketResponse());
        mockMvc.perform(patch("/api/admin/tickets/5/status")
                        .with(TestAuth.admin(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"RESOLVED\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void adminStatusUpdateWithInvalidStatusReturns400() throws Exception {
        mockMvc.perform(patch("/api/admin/tickets/5/status")
                        .with(TestAuth.admin(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"BOGUS\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_ERROR"));
        verify(ticketService, never()).updateStatus(any(), any(), any());
    }

    @Test
    void adminFeedbackSearchRequiresAdminRole() throws Exception {
        mockMvc.perform(get("/api/admin/feedback").with(TestAuth.user(7L)))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminFeedbackRespondReturns200() throws Exception {
        when(feedbackService.respond(eq(3L), any(), any())).thenReturn(new FeedbackResponse());
        mockMvc.perform(post("/api/admin/feedback/3/respond")
                        .with(TestAuth.admin(1L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"response\":\"Thanks\",\"status\":\"REVIEWED\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void adminFeedbackStatsReturns200() throws Exception {
        when(feedbackService.stats()).thenReturn(new FeedbackStatsResponse());
        mockMvc.perform(get("/api/admin/feedback/stats").with(TestAuth.admin(1L)))
                .andExpect(status().isOk());
    }

    @Test
    void analyticsOverviewRequiresAdminRole() throws Exception {
        mockMvc.perform(get("/api/admin/analytics/overview").with(TestAuth.user(7L)))
                .andExpect(status().isForbidden());
    }

    @Test
    void analyticsOverviewWorksForAdmin() throws Exception {
        when(analyticsService.overview()).thenReturn(new OverviewResponse());
        mockMvc.perform(get("/api/admin/analytics/overview").with(TestAuth.admin(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void auditLogsRequiresAdminRole() throws Exception {
        mockMvc.perform(get("/api/admin/audit-logs").with(TestAuth.user(7L)))
                .andExpect(status().isForbidden());
    }
}
