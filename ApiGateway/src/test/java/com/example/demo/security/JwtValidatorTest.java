package com.example.demo.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class JwtValidatorTest {

    private static final String SECRET = "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970";
    private JwtValidator jwtValidator;
    private SecretKey signingKey;

    @BeforeEach
    void setUp() {
        jwtValidator = new JwtValidator();
        ReflectionTestUtils.setField(jwtValidator, "jwtSecret", SECRET);
        signingKey = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    @DisplayName("validateToken accepts access tokens and extracts username, userId, and role")
    void validateToken_acceptsAccessToken() {
        String access = Jwts.builder()
                .subject("priya")
                .claim("username", "priya")
                .claim("userId", 14L)
                .claim("roles", List.of("FACILITY_MANAGER"))
                .claim("tokenType", "access")
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(signingKey)
                .compact();

        assertThat(jwtValidator.validateToken(access)).isTrue();
        assertThat(jwtValidator.extractUsername(access)).isEqualTo("priya");
        assertThat(jwtValidator.extractUserId(access)).isEqualTo(14L);
        assertThat(jwtValidator.extractRole(access)).isEqualTo("FACILITY_MANAGER");
    }

    @Test
    @DisplayName("validateToken rejects refresh tokens and expired tokens on gateway routes")
    void validateToken_rejectsRefreshAndExpiredTokens() {
        String refresh = Jwts.builder()
                .subject("priya")
                .claim("userId", 14L)
                .claim("role", "USER")
                .claim("tokenType", "refresh")
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(signingKey)
                .compact();

        String expired = Jwts.builder()
                .subject("priya")
                .claim("userId", 14L)
                .claim("role", "USER")
                .claim("tokenType", "access")
                .issuedAt(new Date(System.currentTimeMillis() - 120_000))
                .expiration(new Date(System.currentTimeMillis() - 60_000))
                .signWith(signingKey)
                .compact();

        assertThat(jwtValidator.validateToken(refresh)).isFalse();
        assertThat(jwtValidator.validateToken(expired)).isFalse();
    }
}
