package com.example.demo.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

@Component
public class JwtValidator {

    @Value("${jwt.secret}")
    private String jwtSecret;

    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8));
    }

    public boolean validateToken(String token) {
        if (token == null || token.isBlank()) {
            return false;
        }
        try {
            Claims claims = getClaims(token);
            String tokenType = claims.get("tokenType", String.class);
            return tokenType == null || !"refresh".equalsIgnoreCase(tokenType);
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    public String extractUsername(String token) {
        Claims claims = getClaims(token);
        String subject = claims.getSubject();
        return (subject != null && !subject.isBlank()) ? subject : claims.get("username", String.class);
    }

    public Long extractUserId(String token) {
        Object userIdObj = getClaims(token).get("userId");
        if (userIdObj == null) return null;
        if (userIdObj instanceof Number) return ((Number) userIdObj).longValue();
        return Long.valueOf(userIdObj.toString());
    }

    public String extractRole(String token) {
        Claims claims = getClaims(token);
        String role = claims.get("role", String.class);
        if (role != null && !role.isBlank()) {
            return role;
        }
        Object rawRoles = claims.get("roles");
        if (rawRoles instanceof java.util.List<?> list && !list.isEmpty()) {
            return list.get(0).toString();
        }
        return null;
    }

    public java.util.List<String> extractRoles(String token) {
        Claims claims = getClaims(token);
        Object rawRoles = claims.get("roles");
        if (rawRoles instanceof java.util.List<?> list && !list.isEmpty()) {
            return list.stream().map(Object::toString).toList();
        }
        String role = claims.get("role", String.class);
        return (role != null && !role.isBlank()) ? java.util.List.of(role) : java.util.List.of();
    }

    public Claims getClaims(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
