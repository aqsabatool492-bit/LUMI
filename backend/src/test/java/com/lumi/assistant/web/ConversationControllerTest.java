package com.lumi.assistant.web;

import com.lumi.assistant.common.ResourceNotFoundException;
import com.lumi.assistant.config.CorsProperties;
import com.lumi.assistant.config.SecurityConfig;
import com.lumi.assistant.dto.common.PageResponse;
import com.lumi.assistant.dto.conversation.ConversationResponse;
import com.lumi.assistant.dto.conversation.MessageResponse;
import com.lumi.assistant.security.CustomUserDetailsService;
import com.lumi.assistant.security.JwtAuthenticationFilter;
import com.lumi.assistant.security.JwtService;
import com.lumi.assistant.security.RestAccessDeniedHandler;
import com.lumi.assistant.security.RestAuthenticationEntryPoint;
import com.lumi.assistant.service.conversation.ConversationService;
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

@WebMvcTest(ConversationController.class)
@Import({SecurityConfig.class, CorsProperties.class,
        JwtAuthenticationFilter.class,
        RestAuthenticationEntryPoint.class, RestAccessDeniedHandler.class,
        com.lumi.assistant.security.RateLimitFilter.class,
        com.lumi.assistant.config.RateLimitProperties.class})
class ConversationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ConversationService conversationService;

    @MockBean
    private JwtService jwtService;

    @MockBean
    private CustomUserDetailsService userDetailsService;

    @Test
    void unauthenticatedReturns401() throws Exception {
        mockMvc.perform(get("/api/conversations")).andExpect(status().isUnauthorized());
    }

    @Test
    void createConversationUsesPrincipalId() throws Exception {
        when(conversationService.create(eq(7L), any(), any()))
                .thenReturn(new ConversationResponse());
        mockMvc.perform(post("/api/conversations")
                        .with(TestAuth.user(7L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"My chat\"}"))
                .andExpect(status().isCreated());
        verify(conversationService).create(eq(7L), any(), any());
    }

    @Test
    void listConversationsIsScopedToPrincipal() throws Exception {
        Page<ConversationResponse> page = new PageImpl<>(List.of(new ConversationResponse()));
        when(conversationService.listMine(eq(7L), any(), anyInt(), anyInt()))
                .thenReturn(PageResponse.of(page, x -> x));
        mockMvc.perform(get("/api/conversations").with(TestAuth.user(7L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1));
    }

    @Test
    void otherUsersConversationReturns404() throws Exception {
        when(conversationService.getMine(7L, 99L))
                .thenThrow(new ResourceNotFoundException("Conversation", 99L));
        mockMvc.perform(get("/api/conversations/99").with(TestAuth.user(7L)))
                .andExpect(status().isNotFound());
    }

    @Test
    void sendMessageReturnsAssistantReply() throws Exception {
        MessageResponse reply = new MessageResponse();
        when(conversationService.sendMessage(eq(7L), eq(5L), any(), any())).thenReturn(reply);
        mockMvc.perform(post("/api/conversations/5/messages")
                        .with(TestAuth.user(7L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"Hello\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void renameWithBlankTitleReturns400() throws Exception {
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .patch("/api/conversations/5/title")
                        .with(TestAuth.user(7L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_ERROR"));
        verify(conversationService, never()).rename(any(), any(), any(), any());
    }

    @Test
    void sendMessageWithBlankTextReturns400() throws Exception {
        mockMvc.perform(post("/api/conversations/5/messages")
                        .with(TestAuth.user(7L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_ERROR"));
        verify(conversationService, never()).sendMessage(any(), any(), any(), any());
    }
}
