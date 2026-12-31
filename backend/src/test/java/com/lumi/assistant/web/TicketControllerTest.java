package com.lumi.assistant.web;

import com.lumi.assistant.common.ResourceNotFoundException;
import com.lumi.assistant.config.CorsProperties;
import com.lumi.assistant.config.SecurityConfig;
import com.lumi.assistant.dto.common.PageResponse;
import com.lumi.assistant.dto.ticket.TicketReplyResponse;
import com.lumi.assistant.dto.ticket.TicketResponse;
import com.lumi.assistant.security.CustomUserDetailsService;
import com.lumi.assistant.security.JwtAuthenticationFilter;
import com.lumi.assistant.security.JwtService;
import com.lumi.assistant.security.RestAccessDeniedHandler;
import com.lumi.assistant.security.RestAuthenticationEntryPoint;
import com.lumi.assistant.service.ticket.TicketService;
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

@WebMvcTest(TicketController.class)
@Import({SecurityConfig.class, CorsProperties.class,
        JwtAuthenticationFilter.class,
        RestAuthenticationEntryPoint.class, RestAccessDeniedHandler.class,
        com.lumi.assistant.security.RateLimitFilter.class,
        com.lumi.assistant.config.RateLimitProperties.class})
class TicketControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private TicketService ticketService;

    @MockBean
    private JwtService jwtService;

    @MockBean
    private CustomUserDetailsService userDetailsService;

    @Test
    void unauthenticatedRequestReturns401() throws Exception {
        mockMvc.perform(get("/api/tickets"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createTicketUsesPrincipalIdAndReturns201() throws Exception {
        TicketResponse resp = new TicketResponse();
        when(ticketService.createTicket(eq(7L), any(), any())).thenReturn(resp);
        mockMvc.perform(post("/api/tickets")
                        .with(TestAuth.user(7L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subject\":\"Help\",\"description\":\"Desc\",\"category\":\"GENERAL\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true));
        verify(ticketService).createTicket(eq(7L), any(), any());
    }

    @Test
    void createTicketWithInvalidBodyReturns400() throws Exception {
        mockMvc.perform(post("/api/tickets")
                        .with(TestAuth.user(7L))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subject\":\"\",\"description\":\"\",\"category\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_ERROR"));
        verify(ticketService, never()).createTicket(any(), any(), any());
    }

    @Test
    void listTicketsIsScopedToPrincipal() throws Exception {
        Page<TicketResponse> page = new PageImpl<>(List.of(new TicketResponse()));
        when(ticketService.listMyTickets(eq(7L), anyInt(), anyInt()))
                .thenReturn(PageResponse.of(page, x -> x));
        mockMvc.perform(get("/api/tickets").with(TestAuth.user(7L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1));
        verify(ticketService).listMyTickets(eq(7L), anyInt(), anyInt());
    }

    @Test
    void otherUsersTicketReturns404() throws Exception {
        when(ticketService.getMyTicket(eq(7L), eq(99L)))
                .thenThrow(new ResourceNotFoundException("Ticket", 99L));
        mockMvc.perform(get("/api/tickets/99").with(TestAuth.user(7L)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("NOT_FOUND"));
    }

    @Test
    void repliesEndpointReturnsOnlyPublicReplies() throws Exception {
        TicketReplyResponse r = new TicketReplyResponse();
        when(ticketService.listMyReplies(7L, 5L)).thenReturn(List.of(r));
        mockMvc.perform(get("/api/tickets/5/replies").with(TestAuth.user(7L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));
    }

    @Test
    void userCannotReachAdminTicketEndpoint() throws Exception {
        mockMvc.perform(get("/api/admin/tickets").with(TestAuth.user(7L)))
                .andExpect(status().isForbidden());
    }
}
