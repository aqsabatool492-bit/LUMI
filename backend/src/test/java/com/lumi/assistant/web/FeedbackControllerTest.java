package com.lumi.assistant.web;

import com.lumi.assistant.common.ResourceNotFoundException;
import com.lumi.assistant.config.CorsProperties;
import com.lumi.assistant.config.SecurityConfig;
import com.lumi.assistant.dto.common.PageResponse;
import com.lumi.assistant.dto.feedback.FeedbackResponse;
import com.lumi.assistant.security.CustomUserDetailsService;
import com.lumi.assistant.security.JwtAuthenticationFilter;
import com.lumi.assistant.security.JwtService;
import com.lumi.assistant.security.RestAccessDeniedHandler;
import com.lumi.assistant.security.RestAuthenticationEntryPoint;
import com.lumi.assistant.service.feedback.FeedbackService;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(FeedbackController.class)
@Import({SecurityConfig.class, CorsProperties.class,
        JwtAuthenticationFilter.class,
        RestAuthenticationEntryPoint.class, RestAccessDeniedHandler.class,
        com.lumi.assistant.security.RateLimitFilter.class,
        com.lumi.assistant.config.RateLimitProperties.class})
class FeedbackControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private FeedbackService feedbackService;

    @MockBean
    private JwtService jwtService;

    @MockBean
    private CustomUserDetailsService userDetailsService;

    @Test
    void unauthenticatedReturns401() throws Exception {
        mockMvc.perform(get("/api/feedback")).andExpect(status().isUnauthorized());
    }

    @Test
    void createFeedbackUsesPrincipalId() throws Exception {
        when(feedbackService.create(eq(7L), any(), any())).thenReturn(new FeedbackResponse());
        mockMvc.perform(post("/api/feedback")
                        .with(TestAuth.user(7L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"category\":\"GENERAL\",\"subject\":\"Hi\","
                                + "\"message\":\"Great\",\"rating\":5}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true));
        verify(feedbackService).create(eq(7L), any(), any());
    }

    @Test
    void createFeedbackWithInvalidRatingReturns400() throws Exception {
        mockMvc.perform(post("/api/feedback")
                        .with(TestAuth.user(7L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"category\":\"GENERAL\",\"subject\":\"Hi\","
                                + "\"message\":\"Great\",\"rating\":9}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_ERROR"));
        verify(feedbackService, never()).create(any(), any(), any());
    }

    @Test
    void listMineIsScopedToPrincipal() throws Exception {
        Page<FeedbackResponse> page = new PageImpl<>(List.of(new FeedbackResponse()));
        when(feedbackService.listMine(eq(7L), anyInt(), anyInt()))
                .thenReturn(PageResponse.of(page, x -> x));
        mockMvc.perform(get("/api/feedback").with(TestAuth.user(7L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1));
    }

    @Test
    void otherUsersFeedbackReturns404() throws Exception {
        when(feedbackService.getMine(7L, 99L))
                .thenThrow(new ResourceNotFoundException("Feedback", 99L));
        mockMvc.perform(get("/api/feedback/99").with(TestAuth.user(7L)))
                .andExpect(status().isNotFound());
    }

    @Test
    void userCannotReachAdminFeedbackEndpoint() throws Exception {
        mockMvc.perform(get("/api/admin/feedback").with(TestAuth.user(7L)))
                .andExpect(status().isForbidden());
    }
}
