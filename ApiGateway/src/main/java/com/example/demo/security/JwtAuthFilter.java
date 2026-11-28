package com.example.demo.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtValidator jwtValidator;

    public JwtAuthFilter(JwtValidator jwtValidator) {
        this.jwtValidator = jwtValidator;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String path = request.getRequestURI();

        // Handle pre-flight CORS OPTIONS requests immediately
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            addCorsHeaders(response);
            response.setStatus(HttpServletResponse.SC_OK);
            return;
        }

        // Public endpoints: /auth/register, /auth/login, and /auth/refresh (plus infra/docs endpoints)
        boolean isPublicAuth = path.equals("/auth/login")
                || path.equals("/auth/register")
                || path.equals("/auth/refresh");
        boolean isInfraOrDocs = path.equals("/actuator/health")
                || path.equals("/actuator/info")
                || path.startsWith("/swagger-ui")
                || path.startsWith("/v3/api-docs");

        if (isPublicAuth || isInfraOrDocs) {
            filterChain.doFilter(request, response);
            return;
        }

        String authHeader = request.getHeader("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            writeErrorResponse(response, HttpStatus.UNAUTHORIZED, path,
                    "Unauthorized: Missing or invalid Authorization header. A valid Bearer token is required.");
            return;
        }

        String token = authHeader.substring(7).trim();

        if (!jwtValidator.validateToken(token)) {
            writeErrorResponse(response, HttpStatus.UNAUTHORIZED, path,
                    "Unauthorized: Invalid or expired JWT token.");
            return;
        }

        Long userId = jwtValidator.extractUserId(token);
        String username = jwtValidator.extractUsername(token);
        String rawRole = jwtValidator.extractRole(token);
        String normalizedRole = normalizeRole(rawRole);
        String method = request.getMethod();

        // Rule 1: User Management is strictly ADMIN only
        if (path.startsWith("/auth/users")) {
            if (!"ADMIN".equals(normalizedRole)) {
                writeErrorResponse(response, HttpStatus.FORBIDDEN, path,
                        "Forbidden: ADMIN role required to access user management. Current role: " + rawRole);
                return;
            }
        }

        // Rule 2: Only ADMIN can register/update/delete/assign smart meters (users may POST telemetry readings)
        boolean isReadingSubmission = "POST".equalsIgnoreCase(method) && path.matches("/meters/\\d+/readings/?");
        if (!isReadingSubmission && ("POST".equalsIgnoreCase(method) || "PUT".equalsIgnoreCase(method)
                || "PATCH".equalsIgnoreCase(method) || "DELETE".equalsIgnoreCase(method))
                && path.startsWith("/meters")) {
            if (!"ADMIN".equals(normalizedRole)) {
                writeErrorResponse(response, HttpStatus.FORBIDDEN, path,
                        "Forbidden: ADMIN role required to register smart meters. Current role: " + rawRole);
                return;
            }
        }

        // Rule 3: Only ADMIN or FACILITY_MANAGER can resolve alerts or manage thresholds; only ADMIN can delete alerts
        if ("DELETE".equalsIgnoreCase(method) && path.matches("/alerts/\\d+/?")) {
            if (!"ADMIN".equals(normalizedRole)) {
                writeErrorResponse(response, HttpStatus.FORBIDDEN, path,
                        "Forbidden: ADMIN role required to delete alerts. Current role: " + rawRole);
                return;
            }
        }
        if (("PUT".equalsIgnoreCase(method) && path.matches("/alerts/\\d+/resolve/?"))
                || (("POST".equalsIgnoreCase(method) || "PUT".equalsIgnoreCase(method) || "DELETE".equalsIgnoreCase(method))
                && path.startsWith("/alerts/thresholds"))) {
            if (!"ADMIN".equals(normalizedRole) && !"FACILITY_MANAGER".equals(normalizedRole)) {
                writeErrorResponse(response, HttpStatus.FORBIDDEN, path,
                        "Forbidden: ADMIN or FACILITY_MANAGER role required for this alert operation. Current role: " + rawRole);
                return;
            }
        }

        // Wrap request to forward authenticated user context downstream
        final String fUserId = (userId != null) ? userId.toString() : "";
        final String fUsername = (username != null) ? username : "";
        final String fRole = normalizedRole;
        List<String> tokenRoles = jwtValidator.extractRoles(token);
        final String fRoles = (tokenRoles != null && !tokenRoles.isEmpty())
                ? String.join(",", tokenRoles.stream().map(this::normalizeRole).toList())
                : normalizedRole;

        HttpServletRequestWrapper wrappedRequest = new HttpServletRequestWrapper(request) {
            @Override
            public String getHeader(String name) {
                if ("X-User-Id".equalsIgnoreCase(name)) return fUserId;
                if ("X-User-Name".equalsIgnoreCase(name)) return fUsername;
                if ("X-User-Role".equalsIgnoreCase(name)) return fRole;
                if ("X-User-Roles".equalsIgnoreCase(name)) return fRoles;
                return super.getHeader(name);
            }

            @Override
            public Enumeration<String> getHeaders(String name) {
                if ("X-User-Id".equalsIgnoreCase(name)) {
                    return Collections.enumeration(List.of(fUserId));
                }
                if ("X-User-Name".equalsIgnoreCase(name)) {
                    return Collections.enumeration(List.of(fUsername));
                }
                if ("X-User-Role".equalsIgnoreCase(name)) {
                    return Collections.enumeration(List.of(fRole));
                }
                if ("X-User-Roles".equalsIgnoreCase(name)) {
                    return Collections.enumeration(List.of(fRoles));
                }
                return super.getHeaders(name);
            }

            @Override
            public Enumeration<String> getHeaderNames() {
                List<String> names = Collections.list(super.getHeaderNames());
                if (!names.contains("X-User-Id")) names.add("X-User-Id");
                if (!names.contains("X-User-Name")) names.add("X-User-Name");
                if (!names.contains("X-User-Role")) names.add("X-User-Role");
                if (!names.contains("X-User-Roles")) names.add("X-User-Roles");
                return Collections.enumeration(names);
            }
        };

        filterChain.doFilter(wrappedRequest, response);
    }

    private String normalizeRole(String role) {
        if (role == null) return "";
        String upper = role.trim().toUpperCase();
        return upper.startsWith("ROLE_") ? upper.substring(5) : upper;
    }

    private void addCorsHeaders(HttpServletResponse response) {
        response.setHeader("Access-Control-Allow-Origin", "http://localhost:5173");
        response.setHeader("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS, PATCH");
        response.setHeader("Access-Control-Allow-Headers", "Authorization, Content-Type, Accept, X-Requested-With, Origin");
        response.setHeader("Access-Control-Allow-Credentials", "true");
        response.setHeader("Access-Control-Max-Age", "3600");
    }

    private void writeErrorResponse(HttpServletResponse response, HttpStatus status, String path, String message) throws IOException {
        addCorsHeaders(response);
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        String escapedMessage = message.replace("\\", "\\\\").replace("\"", "\\\"");
        String escapedPath = (path != null ? path : "").replace("\\", "\\\\").replace("\"", "\\\"");
        String json = String.format(
                "{\"timestamp\":\"%s\",\"status\":%d,\"error\":\"%s\",\"message\":\"%s\",\"path\":\"%s\"}",
                LocalDateTime.now(),
                status.value(),
                status.getReasonPhrase(),
                escapedMessage,
                escapedPath
        );
        response.getWriter().write(json);
    }
}
