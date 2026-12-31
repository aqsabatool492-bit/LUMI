package com.lumi.assistant.security;

import com.lumi.assistant.config.RateLimitProperties;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** Unit tests for RateLimitFilter — no Spring context. */
class RateLimitFilterTest {

    private static RateLimitProperties props(int authLimit) {
        RateLimitProperties p = new RateLimitProperties();
        p.setEnabled(true);
        p.setAuthRequestsPerWindow(authLimit);
        p.setWebhookRequestsPerWindow(5);
        p.setWindowSeconds(60);
        return p;
    }

    @Test
    void allowsUpToLimitThenReturns429() throws Exception {
        RateLimitFilter filter = new RateLimitFilter(props(2));
        FilterChain chain = mock(FilterChain.class);

        for (int i = 0; i < 2; i++) {
            MockHttpServletRequest req = new MockHttpServletRequest("POST", "/api/auth/login");
            req.setRemoteAddr("10.0.0.1");
            MockHttpServletResponse res = new MockHttpServletResponse();
            filter.doFilter(req, res, chain);
            assertEquals(200, res.getStatus());
        }
        MockHttpServletRequest req = new MockHttpServletRequest("POST", "/api/auth/login");
        req.setRemoteAddr("10.0.0.1");
        MockHttpServletResponse res = new MockHttpServletResponse();
        filter.doFilter(req, res, chain);
        assertEquals(429, res.getStatus());
        assertTrue(res.getContentAsString().contains("RATE_LIMITED"));
        verify(chain, times(2)).doFilter(any(), any());
    }

    @Test
    void differentClientIpIsNotAffected() throws Exception {
        RateLimitFilter filter = new RateLimitFilter(props(1));
        FilterChain chain = mock(FilterChain.class);

        MockHttpServletRequest a = new MockHttpServletRequest("POST", "/api/auth/login");
        a.setRemoteAddr("10.0.0.1");
        filter.doFilter(a, new MockHttpServletResponse(), chain);

        MockHttpServletRequest b = new MockHttpServletRequest("POST", "/api/auth/login");
        b.setRemoteAddr("10.0.0.2");
        MockHttpServletResponse resB = new MockHttpServletResponse();
        filter.doFilter(b, resB, chain);
        assertEquals(200, resB.getStatus());
    }

    @Test
    void disabledLimiterPassesEverything() throws Exception {
        RateLimitProperties p = props(1);
        p.setEnabled(false);
        RateLimitFilter filter = new RateLimitFilter(p);
        FilterChain chain = mock(FilterChain.class);
        for (int i = 0; i < 5; i++) {
            MockHttpServletRequest req = new MockHttpServletRequest("POST", "/api/auth/login");
            req.setRemoteAddr("10.0.0.1");
            MockHttpServletResponse res = new MockHttpServletResponse();
            filter.doFilter(req, res, chain);
            assertEquals(200, res.getStatus());
        }
        verify(chain, times(5)).doFilter(any(), any());
    }

    @Test
    void unrelatedPathIsNotLimited() throws Exception {
        RateLimitFilter filter = new RateLimitFilter(props(1));
        FilterChain chain = mock(FilterChain.class);
        for (int i = 0; i < 5; i++) {
            MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/tickets");
            req.setRemoteAddr("10.0.0.1");
            MockHttpServletResponse res = new MockHttpServletResponse();
            filter.doFilter(req, res, chain);
            assertEquals(200, res.getStatus());
        }
        verify(chain, times(5)).doFilter(any(), any());
    }
}
