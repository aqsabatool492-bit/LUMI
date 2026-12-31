package com.lumi.assistant.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;

import java.util.Base64;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Unit tests for JwtService — no Spring context, no database. */
class JwtServiceTest {

    private static JwtProperties props(String secret) {
        JwtProperties p = new JwtProperties();
        p.setSecret(secret);
        p.setAccessTokenExpiryMinutes(60);
        return p;
    }

    private static String validSecret() {
        byte[] bytes = new byte[48];
        for (int i = 0; i < bytes.length; i++) bytes[i] = (byte) (i + 1);
        return Base64.getEncoder().encodeToString(bytes);
    }

    @Test
    void generatesAndParsesTokenWithClaims() {
        JwtService service = new JwtService(props(validSecret()));
        String token = service.generateAccessToken(42L, "demo@lumi.local", List.of("USER"));

        Claims claims = service.parse(token);
        assertEquals("42", claims.getSubject());
        assertEquals("demo@lumi.local", claims.get("email", String.class));
        @SuppressWarnings("unchecked")
        List<String> roles = claims.get("roles", List.class);
        assertEquals(List.of("USER"), roles);
        assertNotNull(claims.getExpiration());
        assertTrue(claims.getExpiration().after(claims.getIssuedAt()));
    }

    @Test
    void rejectsTokenSignedWithDifferentKey() {
        JwtService issuer = new JwtService(props(validSecret()));
        String token = issuer.generateAccessToken(1L, "a@b.com", List.of("USER"));

        byte[] other = new byte[48];
        for (int i = 0; i < other.length; i++) other[i] = (byte) (200 - i);
        JwtService verifier = new JwtService(props(Base64.getEncoder().encodeToString(other)));

        assertThrows(JwtException.class, () -> verifier.parse(token));
    }

    @Test
    void rejectsTamperedToken() {
        JwtService service = new JwtService(props(validSecret()));
        String token = service.generateAccessToken(1L, "a@b.com", List.of("USER"));
        String tampered = token.substring(0, token.length() - 2) + "xx";
        assertThrows(JwtException.class, () -> service.parse(tampered));
    }

    @Test
    void failsFastWhenSecretMissing() {
        assertThrows(IllegalStateException.class, () -> new JwtService(props("")));
    }

    @Test
    void failsFastWhenSecretTooShort() {
        String shortSecret = Base64.getEncoder().encodeToString(new byte[16]);
        assertThrows(IllegalStateException.class, () -> new JwtService(props(shortSecret)));
    }

    @Test
    void failsFastWhenSecretIsNotBase64() {
        assertThrows(IllegalStateException.class,
                () -> new JwtService(props("this-is-not-base64-and-is-long-enough-to-pass-length")));
    }

    @Test
    void rejectsExpiredToken() {
        JwtService service = new JwtService(props(validSecret()));
        byte[] keyBytes = Base64.getDecoder().decode(validSecret());
        String expired = Jwts.builder()
                .subject("1")
                .claim("email", "a@b.com")
                .claim("roles", List.of("USER"))
                .issuedAt(new Date(System.currentTimeMillis() - 120_000L))
                .expiration(new Date(System.currentTimeMillis() - 60_000L))
                .signWith(Keys.hmacShaKeyFor(keyBytes))
                .compact();
        assertThrows(JwtException.class, () -> service.parse(expired));
    }

    @Test
    void rejectsMalformedToken() {
        JwtService service = new JwtService(props(validSecret()));
        assertThrows(JwtException.class, () -> service.parse("not-a-jwt"));
        assertThrows(JwtException.class, () -> service.parse("a.b.c"));
    }

    @Test
    void withoutIssuerOldTokensStillParse() {
        JwtService service = new JwtService(props(validSecret()));
        String token = service.generateAccessToken(1L, "a@b.com", List.of("USER"));
        assertNull(service.parse(token).getIssuer());
    }

    @Test
    void withIssuerTokenCarriesIssAndWrongIssuerIsRejected() {
        JwtProperties p = props(validSecret());
        p.setIssuer("lumi-backend");
        JwtService service = new JwtService(p);
        String token = service.generateAccessToken(1L, "a@b.com", List.of("USER"));
        assertEquals("lumi-backend", service.parse(token).getIssuer());

        JwtProperties other = props(validSecret());
        other.setIssuer("someone-else");
        JwtService otherService = new JwtService(other);
        assertThrows(JwtException.class, () -> otherService.parse(token));
    }

    @Test
    void withIssuerTokenWithoutIssIsRejected() {
        JwtProperties p = props(validSecret());
        p.setIssuer("lumi-backend");
        JwtService service = new JwtService(p);
        // Token issued before the issuer was configured (no iss claim).
        JwtService legacy = new JwtService(props(validSecret()));
        String legacyToken = legacy.generateAccessToken(1L, "a@b.com", List.of("USER"));
        assertThrows(JwtException.class, () -> service.parse(legacyToken));
    }

    @Test
    void tokenHeaderUsesHmacSha256OrStronger() {
        JwtService service = new JwtService(props(validSecret()));
        String token = service.generateAccessToken(1L, "a@b.com", List.of("USER"));
        String headerJson = new String(Base64.getUrlDecoder().decode(token.split("\\.")[0]));
        // jjwt picks the HMAC strength from the key size: 32B -> HS256, 48B -> HS384, 64B -> HS512.
        assertTrue(headerJson.contains("\"alg\":\"HS256\"")
                || headerJson.contains("\"alg\":\"HS384\"")
                || headerJson.contains("\"alg\":\"HS512\""), headerJson);
    }
}
