package com.example.demo.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class JwtUtil {

    private final String jwtSecret;
    private final long jwtExpirationMs;
    private final long jwtRefreshExpirationMs;

    public JwtUtil(
            @Value("${jwt.secret}") String jwtSecret,
            @Value("${jwt.expiration}") long jwtExpirationMs,
            @Value("${jwt.refresh-expiration:604800000}") long jwtRefreshExpirationMs) {
        this.jwtSecret = jwtSecret;
        this.jwtExpirationMs = jwtExpirationMs;
        this.jwtRefreshExpirationMs = jwtRefreshExpirationMs;
    }

    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
    }

    public String generateToken(Long userId, String username, String role) {
        return buildToken(userId, username, role, "access", jwtExpirationMs);
    }

    public String generateRefreshToken(Long userId, String username, String role) {
        return buildToken(userId, username, role, "refresh", jwtRefreshExpirationMs);
    }

    public boolean isRefreshToken(String token) {
        try {
            return "refresh".equalsIgnoreCase(getClaims(token).get("tokenType", String.class));
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    public boolean isAccessToken(String token) {
        try {
            String tokenType = getClaims(token).get("tokenType", String.class);
            return tokenType == null || "access".equalsIgnoreCase(tokenType);
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    public boolean isTokenExpired(String token) {
        try {
            Date expiration = getClaims(token).getExpiration();
            return expiration != null && expiration.before(new Date());
        } catch (ExpiredJwtException e) {
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return true;
        }
    }

    private String buildToken(Long userId, String username, String role, String tokenType, long ttlMs) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + ttlMs);
        List<String> roles = (role != null && !role.isBlank()) ? List.of(role) : List.of();

        return Jwts.builder()
                .subject(username)
                .claim("username", username)
                .claim("userId", userId)
                .claim("role", role)
                .claim("roles", roles)
                .claim("tokenType", tokenType)
                .issuedAt(now)
                .expiration(expiryDate)
                .signWith(getSigningKey())
                .compact();
    }

    public String generateToken(String username, String role) {
        return generateToken(null, username, role);
    }

    public Long extractUserId(String token) {
        Object userIdObj = getClaims(token).get("userId");
        if (userIdObj == null) return null;
        if (userIdObj instanceof Number) return ((Number) userIdObj).longValue();
        return Long.valueOf(userIdObj.toString());
    }

    public String extractUsername(String token) {
        Claims claims = getClaims(token);
        String subject = claims.getSubject();
        return (subject != null && !subject.isBlank()) ? subject : claims.get("username", String.class);
    }

    public String extractRole(String token) {
        String role = getClaims(token).get("role", String.class);
        if (role != null && !role.isBlank()) {
            return role;
        }
        List<String> roles = extractRoles(token);
        return roles.isEmpty() ? null : roles.get(0);
    }

    public List<String> extractRoles(String token) {
        Claims claims = getClaims(token);
        Object rawRoles = claims.get("roles");
        if (rawRoles instanceof List<?> list) {
            return list.stream().map(Object::toString).collect(Collectors.toList());
        }
        String role = claims.get("role", String.class);
        return (role != null && !role.isBlank()) ? List.of(role) : List.of();
    }

    public boolean validateToken(String token) {
        if (token == null || token.isBlank()) {
            return false;
        }
        try {
            getClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    private Claims getClaims(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
