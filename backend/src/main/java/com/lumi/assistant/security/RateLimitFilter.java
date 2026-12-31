package com.lumi.assistant.security;

import com.lumi.assistant.config.RateLimitProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Simple fixed-window, per-client-IP rate limiter for the authentication and
 * Dialogflow webhook endpoints.
 *
 * <p>In-memory and instance-local: it does not coordinate across multiple
 * application instances. Production deployments should also rate limit at the
 * edge/proxy. Disabled when {@code lumi.rate-limit.enabled=false}.</p>
 */
@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private final RateLimitProperties properties;
    private final Map<String, Window> windows = new ConcurrentHashMap<>();

    public RateLimitFilter(RateLimitProperties properties) {
        this.properties = properties;
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain)
            throws ServletException, IOException {
        if (!properties.isEnabled()) {
            filterChain.doFilter(request, response);
            return;
        }
        String path = request.getRequestURI();
        int limit = limitFor(path);
        if (limit <= 0) {
            filterChain.doFilter(request, response);
            return;
        }
        String key = bucket(path) + "|" + clientIp(request);
        if (!allow(key, limit)) {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.getWriter().write(
                    "{\"success\":false,\"message\":\"Too many requests\",\"errorCode\":\"RATE_LIMITED\"}");
            return;
        }
        filterChain.doFilter(request, response);
    }

    private int limitFor(String path) {
        if (path.startsWith("/api/auth/")) {
            return properties.getAuthRequestsPerWindow();
        }
        if (path.equals("/api/dialogflow/webhook")) {
            return properties.getWebhookRequestsPerWindow();
        }
        return 0;
    }

    private static String bucket(String path) {
        if (path.startsWith("/api/auth/")) {
            return "auth";
        }
        return "webhook";
    }

    private boolean allow(String key, int limit) {
        long now = System.currentTimeMillis();
        long windowMillis = properties.getWindowSeconds() * 1000L;
        Window w = windows.computeIfAbsent(key, k -> new Window(now, 0));
        synchronized (w) {
            if (now - w.start >= windowMillis) {
                w.start = now;
                w.count = 0;
            }
            if (w.count >= limit) {
                return false;
            }
            w.count++;
            return true;
        }
    }

    private static String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            int comma = forwarded.indexOf(',');
            return (comma > 0 ? forwarded.substring(0, comma) : forwarded).trim();
        }
        return request.getRemoteAddr();
    }

    private static final class Window {
        long start;
        int count;

        Window(long start, int count) {
            this.start = start;
            this.count = count;
        }
    }
}
