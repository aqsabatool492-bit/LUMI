package com.lumi.assistant.web;

import com.lumi.assistant.config.CorsProperties;
import com.lumi.assistant.config.DialogflowProperties;
import com.lumi.assistant.config.SecurityConfig;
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
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Smoke test: the health endpoint is public and returns the standard envelope.
 * Uses @WebMvcTest so no database connection is required. The real JWT filter
 * runs (with mocked collaborators) so the filter chain is exercised end to end.
 */
@WebMvcTest(HealthController.class)
@Import({SecurityConfig.class, CorsProperties.class,
        JwtAuthenticationFilter.class,
        RestAuthenticationEntryPoint.class, RestAccessDeniedHandler.class,
        com.lumi.assistant.security.RateLimitFilter.class,
        com.lumi.assistant.config.RateLimitProperties.class})
class HealthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private JwtService jwtService;

    @MockBean
    private CustomUserDetailsService userDetailsService;

    @MockBean
    private DialogflowProperties dialogflowProperties;

    @Test
    void healthEndpointIsPublicAndReturnsUp() throws Exception {
        when(dialogflowProperties.isConfigured()).thenReturn(false);
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("UP"))
                .andExpect(jsonPath("$.data.dialogflowConfigured").value(false));
    }

    @Test
    void protectedEndpointWithoutTokenReturns401Json() throws Exception {
        mockMvc.perform(get("/api/admin/anything"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errorCode").value("UNAUTHORIZED"));
    }
}
