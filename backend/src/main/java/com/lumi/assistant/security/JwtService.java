package com.lumi.assistant.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Base64;
import java.util.Date;
import java.util.List;

/**
 * Issues and validates HMAC-SHA JWT access tokens (HS256 or stronger — jjwt
 * selects the strength from the key size: 32B -> HS256, 48B -> HS384, 64B -> HS512).
 *
 * <p>Token claims: sub = user id, email, roles (list), iat, exp.
 * The signing key comes from {@code lumi.jwt.secret} (Base64, >= 32 bytes).
 * If the secret is missing or too short the service fails fast at startup.</p>
 */
@Service
public class JwtService {

    private final SecretKey key;
    private final long accessTokenExpiryMillis;
    private final String issuer;

    public JwtService(JwtProperties props) {
        String raw = props.getSecret();
        if (raw == null || raw.isBlank()) {
            throw new IllegalStateException(
                    "LUMI_JWT_SECRET is not set. Provide a Base64-encoded secret of at least 32 bytes.");
        }
        if (!raw.equals(raw.trim())) {
            throw new IllegalStateException(
                    "LUMI_JWT_SECRET must not have leading or trailing whitespace.");
        }
        byte[] keyBytes;
        try {
            keyBytes = Base64.getDecoder().decode(raw);
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException(
                    "LUMI_JWT_SECRET must be Base64-encoded (e.g. `openssl rand -base64 48`).", ex);
        }
        if (keyBytes.length < 32) {
            throw new IllegalStateException(
                    "LUMI_JWT_SECRET must decode to at least 32 bytes (256 bits).");
        }
        this.key = Keys.hmacShaKeyFor(keyBytes);
        this.accessTokenExpiryMillis = props.getAccessTokenExpiryMinutes() * 60_000L;
        this.issuer = props.getIssuer() == null ? "" : props.getIssuer().trim();
    }

    public String generateAccessToken(Long userId, String email, List<String> roles) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + accessTokenExpiryMillis);
        var builder = Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("email", email)
                .claim("roles", roles)
                .issuedAt(now)
                .expiration(expiry);
        if (!issuer.isEmpty()) {
            builder.issuer(issuer);
        }
        return builder.signWith(key).compact();
    }

    public long getAccessTokenExpirySeconds() {
        return accessTokenExpiryMillis / 1000L;
    }

    /** Parses and verifies the token; throws JwtException if invalid or expired. */
    public Claims parse(String token) {
        var parser = Jwts.parser().verifyWith(key);
        if (!issuer.isEmpty()) {
            parser.requireIssuer(issuer);
        }
        return parser.build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
