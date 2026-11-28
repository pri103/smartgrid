package com.example.demo.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JwtAuthFilterTest {

    @Mock
    private JwtValidator jwtValidator;

    @Mock
    private FilterChain filterChain;

    @InjectMocks
    private JwtAuthFilter jwtAuthFilter;

    private MockHttpServletRequest request;
    private MockHttpServletResponse response;

    @BeforeEach
    void setUp() {
        request = new MockHttpServletRequest();
        response = new MockHttpServletResponse();
    }

    @Test
    @DisplayName("Public routes (/auth/*) bypass authentication filter")
    void publicRoutes_bypassAuth() throws ServletException, IOException {
        request.setRequestURI("/auth/login");
        request.setMethod("POST");

        jwtAuthFilter.doFilterInternal(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
        assertThat(response.getStatus()).isEqualTo(200);
    }

    @Test
    @DisplayName("Protected routes without Authorization header return 401 UNAUTHORIZED")
    void protectedRoute_missingToken_returns401() throws ServletException, IOException {
        request.setRequestURI("/meters");
        request.setMethod("GET");

        jwtAuthFilter.doFilterInternal(request, response, filterChain);

        verify(filterChain, never()).doFilter(any(), any());
        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).contains("Missing or invalid Authorization header");
    }

    @Test
    @DisplayName("Protected routes with invalid JWT token return 401 UNAUTHORIZED")
    void protectedRoute_invalidToken_returns401() throws ServletException, IOException {
        request.setRequestURI("/meters");
        request.setMethod("GET");
        request.addHeader("Authorization", "Bearer invalid.jwt.token");

        when(jwtValidator.validateToken("invalid.jwt.token")).thenReturn(false);

        jwtAuthFilter.doFilterInternal(request, response, filterChain);

        verify(filterChain, never()).doFilter(any(), any());
        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).contains("Invalid or expired JWT token");
    }

    @Test
    @DisplayName("POST /meters as USER role returns 403 FORBIDDEN")
    void postMeters_asUserRole_returns403() throws ServletException, IOException {
        request.setRequestURI("/meters");
        request.setMethod("POST");
        request.addHeader("Authorization", "Bearer valid.user.token");

        when(jwtValidator.validateToken("valid.user.token")).thenReturn(true);
        when(jwtValidator.extractRole("valid.user.token")).thenReturn("USER");

        jwtAuthFilter.doFilterInternal(request, response, filterChain);

        verify(filterChain, never()).doFilter(any(), any());
        assertThat(response.getStatus()).isEqualTo(403);
        assertThat(response.getContentAsString()).contains("ADMIN role required to register smart meters");
    }

    @Test
    @DisplayName("POST /meters as ADMIN role passes filter chain")
    void postMeters_asAdminRole_allowed() throws ServletException, IOException {
        request.setRequestURI("/meters");
        request.setMethod("POST");
        request.addHeader("Authorization", "Bearer valid.admin.token");

        when(jwtValidator.validateToken("valid.admin.token")).thenReturn(true);
        when(jwtValidator.extractRole("valid.admin.token")).thenReturn("ADMIN");

        jwtAuthFilter.doFilterInternal(request, response, filterChain);

        verify(filterChain).doFilter(any(), eq(response));
    }
}

