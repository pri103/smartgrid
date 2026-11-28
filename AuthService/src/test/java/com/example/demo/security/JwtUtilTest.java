package com.example.demo.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class JwtUtilTest {

    private static final String SECRET = "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970";
    private JwtUtil jwtUtil;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil(SECRET, 3_600_000L, 604_800_000L);
    }

    @Test
    @DisplayName("generateToken: includes username, userId, role, roles, and access tokenType claims")
    void generateToken_containsExpectedClaims() {
        String token = jwtUtil.generateToken(42L, "priya", "FACILITY_MANAGER");

        assertThat(jwtUtil.validateToken(token)).isTrue();
        assertThat(jwtUtil.isAccessToken(token)).isTrue();
        assertThat(jwtUtil.isRefreshToken(token)).isFalse();
        assertThat(jwtUtil.isTokenExpired(token)).isFalse();

        assertThat(jwtUtil.extractUserId(token)).isEqualTo(42L);
        assertThat(jwtUtil.extractUsername(token)).isEqualTo("priya");
        assertThat(jwtUtil.extractRole(token)).isEqualTo("FACILITY_MANAGER");
        assertThat(jwtUtil.extractRoles(token)).containsExactly("FACILITY_MANAGER");

        Claims claims = Jwts.parser()
                .verifyWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)))
                .build()
                .parseSignedClaims(token)
                .getPayload();
        assertThat(claims.get("username", String.class)).isEqualTo("priya");
        assertThat(claims.get("roles", List.class)).containsExactly("FACILITY_MANAGER");
    }

    @Test
    @DisplayName("generateRefreshToken: creates refresh token distinguishable from access token")
    void generateRefreshToken_setsRefreshTokenType() {
        String refresh = jwtUtil.generateRefreshToken(7L, "admin", "ADMIN");

        assertThat(jwtUtil.validateToken(refresh)).isTrue();
        assertThat(jwtUtil.isRefreshToken(refresh)).isTrue();
        assertThat(jwtUtil.isAccessToken(refresh)).isFalse();
        assertThat(jwtUtil.extractUserId(refresh)).isEqualTo(7L);
        assertThat(jwtUtil.extractUsername(refresh)).isEqualTo("admin");
        assertThat(jwtUtil.extractRoles(refresh)).containsExactly("ADMIN");
    }

    @Test
    @DisplayName("validateToken & isTokenExpired: reject expired tokens")
    void expiredToken_isRejected() {
        JwtUtil shortLived = new JwtUtil(SECRET, -1_000L, -1_000L);
        String expiredAccess = shortLived.generateToken(1L, "expired_user", "USER");
        String expiredRefresh = shortLived.generateRefreshToken(1L, "expired_user", "USER");

        assertThat(jwtUtil.validateToken(expiredAccess)).isFalse();
        assertThat(jwtUtil.isAccessToken(expiredAccess)).isFalse();
        assertThat(jwtUtil.isTokenExpired(expiredAccess)).isTrue();
        assertThat(jwtUtil.isRefreshToken(expiredRefresh)).isFalse();
    }

    @Test
    @DisplayName("validateToken: rejects malformed, tampered, wrong-secret, null, and blank tokens")
    void invalidTokens_areRejected() {
        String valid = jwtUtil.generateToken(1L, "alice", "USER");
        String tampered = valid.substring(0, valid.length() - 4) + "xxxx";

        String otherSecretToken = Jwts.builder()
                .subject("alice")
                .claim("userId", 1L)
                .claim("role", "USER")
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(Keys.hmacShaKeyFor("999E635266556A586E3272357538782F413F4428472B4B6250645367566B5999".getBytes(StandardCharsets.UTF_8)))
                .compact();

        assertThat(jwtUtil.validateToken(tampered)).isFalse();
        assertThat(jwtUtil.validateToken("not.a.jwt")).isFalse();
        assertThat(jwtUtil.validateToken(otherSecretToken)).isFalse();
        assertThat(jwtUtil.validateToken(null)).isFalse();
        assertThat(jwtUtil.validateToken("   ")).isFalse();
    }
}
