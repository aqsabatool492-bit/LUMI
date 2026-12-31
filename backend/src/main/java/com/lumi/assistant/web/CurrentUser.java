package com.lumi.assistant.web;

import com.lumi.assistant.security.UserPrincipal;
import com.lumi.assistant.service.audit.AuditActor;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Helpers for reading the authenticated principal in controllers.
 *
 * <p>The user id always comes from the JWT-backed {@link UserPrincipal} — never
 * from a request body or path variable — so a caller cannot act as another
 * user.</p>
 */
public final class CurrentUser {

    private CurrentUser() {
    }

    public static UserPrincipal principal() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof UserPrincipal p)) {
            throw new IllegalStateException("No authenticated user in context");
        }
        return p;
    }

    public static Long id() {
        return principal().getUserId();
    }

    public static AuditActor actor(HttpServletRequest request) {
        UserPrincipal p = principal();
        String ip = clientIp(request);
        String ua = request == null ? null : request.getHeader("User-Agent");
        return new AuditActor(p.getUserId(), p.getEmail(), ip, ua);
    }

    private static String clientIp(HttpServletRequest request) {
        if (request == null) return null;
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            int comma = forwarded.indexOf(',');
            return (comma > 0 ? forwarded.substring(0, comma) : forwarded).trim();
        }
        return request.getRemoteAddr();
    }
}
