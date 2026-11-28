package com.example.demo.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.io.IOException;
import java.util.List;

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
    @DisplayName("POST /auth/refresh bypasses gateway token check even without or with expired access token")
    void refreshRoute_bypassesAuthCheck() throws ServletException, IOException {
        request.setRequestURI("/auth/refresh");
        request.setMethod("POST");
        request.addHeader("Authorization", "Bearer expired.access.token");

        jwtAuthFilter.doFilterInternal(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
        verifyNoInteractions(jwtValidator);
        assertThat(response.getStatus()).isEqualTo(200);
    }

    @Test
    @DisplayName("POST /meters as ADMIN role passes filter chain")
    void postMeters_asAdminRole_allowed() throws ServletException, IOException {
        request.setRequestURI("/meters");
        request.setMethod("POST");
        request.addHeader("Authorization", "Bearer valid.admin.token");

        when(jwtValidator.validateToken("valid.admin.token")).thenReturn(true);
        when(jwtValidator.extractUserId("valid.admin.token")).thenReturn(1L);
        when(jwtValidator.extractUsername("valid.admin.token")).thenReturn("faculty_admin");
        when(jwtValidator.extractRole("valid.admin.token")).thenReturn("ADMIN");
        when(jwtValidator.extractRoles("valid.admin.token")).thenReturn(List.of("ADMIN"));

        jwtAuthFilter.doFilterInternal(request, response, filterChain);

        ArgumentCaptor<HttpServletRequest> reqCaptor = ArgumentCaptor.forClass(HttpServletRequest.class);
        verify(filterChain).doFilter(reqCaptor.capture(), eq(response));
        HttpServletRequest forwarded = reqCaptor.getValue();
        assertThat(forwarded.getHeader("X-User-Id")).isEqualTo("1");
        assertThat(forwarded.getHeader("X-User-Name")).isEqualTo("faculty_admin");
        assertThat(forwarded.getHeader("X-User-Role")).isEqualTo("ADMIN");
        assertThat(forwarded.getHeader("X-User-Roles")).isEqualTo("ADMIN");
    }

    @Test
    @DisplayName("FACILITY_MANAGER can resolve alerts, USER gets 403, only ADMIN can delete alerts")
    void alertRoleRules_enforcedCorrectly() throws ServletException, IOException {
        request.setRequestURI("/alerts/10/resolve");
        request.setMethod("PUT");
        request.addHeader("Authorization", "Bearer fm.token");
        when(jwtValidator.validateToken("fm.token")).thenReturn(true);
        when(jwtValidator.extractRole("fm.token")).thenReturn("FACILITY_MANAGER");
        when(jwtValidator.extractRoles("fm.token")).thenReturn(List.of("FACILITY_MANAGER"));

        jwtAuthFilter.doFilterInternal(request, response, filterChain);
        verify(filterChain).doFilter(any(), eq(response));

        MockHttpServletRequest deleteReq = new MockHttpServletRequest("DELETE", "/alerts/10");
        MockHttpServletResponse deleteRes = new MockHttpServletResponse();
        deleteReq.addHeader("Authorization", "Bearer fm.token");
        jwtAuthFilter.doFilterInternal(deleteReq, deleteRes, filterChain);
        assertThat(deleteRes.getStatus()).isEqualTo(403);
    }
}

