package com.lumi.assistant.web;

import com.lumi.assistant.config.CorsProperties;
import com.lumi.assistant.config.DialogflowProperties;
import com.lumi.assistant.config.SecurityConfig;
import com.lumi.assistant.dialogflow.DialogflowWebhookService;
import com.lumi.assistant.dto.dialogflow.WebhookResponseDto;
import com.lumi.assistant.security.CustomUserDetailsService;
import com.lumi.assistant.security.JwtAuthenticationFilter;
import com.lumi.assistant.security.JwtService;
import com.lumi.assistant.security.RestAccessDeniedHandler;
import com.lumi.assistant.security.RestAuthenticationEntryPoint;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(DialogflowWebhookController.class)
@Import({SecurityConfig.class, CorsProperties.class,
        JwtAuthenticationFilter.class,
        RestAuthenticationEntryPoint.class, RestAccessDeniedHandler.class,
        com.lumi.assistant.security.RateLimitFilter.class,
        com.lumi.assistant.config.RateLimitProperties.class,
        com.lumi.assistant.dialogflow.WebhookReplayGuard.class})
class DialogflowWebhookControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private DialogflowWebhookService webhookService;

    @MockBean
    private DialogflowProperties dialogflowProperties;

    @MockBean
    private JwtService jwtService;

    @MockBean
    private CustomUserDetailsService userDetailsService;

    private static final String BODY =
            "{\"session\":\"projects/p/agent/sessions/s1\",\"queryResult\":{"
            + "\"queryText\":\"help\",\"action\":\"support\","
            + "\"intent\":{\"displayName\":\"Support\"}}}";

    @Test
    void missingSecretReturns401() throws Exception {
        when(dialogflowProperties.getWebhookSecret()).thenReturn("s3cret");
        mockMvc.perform(post("/api/dialogflow/webhook")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnauthorized());
        verify(webhookService, never()).handle(any());
    }

    @Test
    void wrongSecretReturns401() throws Exception {
        when(dialogflowProperties.getWebhookSecret()).thenReturn("s3cret");
        mockMvc.perform(post("/api/dialogflow/webhook")
                        .header("X-Dialogflow-Webhook-Secret", "wrong")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void noSecretConfiguredReturns503() throws Exception {
        when(dialogflowProperties.getWebhookSecret()).thenReturn("");
        mockMvc.perform(post("/api/dialogflow/webhook")
                        .header("X-Dialogflow-Webhook-Secret", "anything")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isServiceUnavailable());
    }

    @Test
    void validSecretReturnsFulfillment() throws Exception {
        when(dialogflowProperties.getWebhookSecret()).thenReturn("s3cret");
        when(webhookService.handle(any()))
                .thenReturn(new WebhookResponseDto("I can create a support ticket."));
        mockMvc.perform(post("/api/dialogflow/webhook")
                        .header("X-Dialogflow-Webhook-Secret", "s3cret")
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fulfillmentText")
                        .value("I can create a support ticket."));
    }

    @Test
    void staleTimestampIsRejected() throws Exception {
        when(dialogflowProperties.getWebhookSecret()).thenReturn("s3cret");
        long stale = java.time.Instant.now().getEpochSecond() - 3600;
        mockMvc.perform(post("/api/dialogflow/webhook")
                        .header("X-Dialogflow-Webhook-Secret", "s3cret")
                        .header("X-Dialogflow-Webhook-Timestamp", String.valueOf(stale))
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnauthorized());
        verify(webhookService, never()).handle(any());
    }

    @Test
    void freshTimestampIsAccepted() throws Exception {
        when(dialogflowProperties.getWebhookSecret()).thenReturn("s3cret");
        when(webhookService.handle(any()))
                .thenReturn(new WebhookResponseDto("ok"));
        long now = java.time.Instant.now().getEpochSecond();
        mockMvc.perform(post("/api/dialogflow/webhook")
                        .header("X-Dialogflow-Webhook-Secret", "s3cret")
                        .header("X-Dialogflow-Webhook-Timestamp", String.valueOf(now))
                        .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk());
    }
}
