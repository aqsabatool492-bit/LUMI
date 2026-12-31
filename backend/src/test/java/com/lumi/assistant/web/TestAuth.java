package com.lumi.assistant.web;

import com.lumi.assistant.security.UserPrincipal;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.List;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;

/** Builds a JWT-like authenticated principal for @WebMvcTest controller tests. */
public final class TestAuth {

    private TestAuth() {
    }

    public static RequestPostProcessor user(long userId) {
        return principal(userId, "user@example.com", List.of("ROLE_USER"));
    }

    public static RequestPostProcessor admin(long userId) {
        return principal(userId, "admin@example.com", List.of("ROLE_USER", "ROLE_ADMIN"));
    }

    private static RequestPostProcessor principal(long userId, String email, List<String> roles) {
        UserPrincipal p = new UserPrincipal(userId, email, "hash", true,
                roles.stream().map(r -> (org.springframework.security.core.GrantedAuthority)
                        new SimpleGrantedAuthority(r)).toList());
        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(p, null, p.getAuthorities());
        return authentication(auth);
    }
}
