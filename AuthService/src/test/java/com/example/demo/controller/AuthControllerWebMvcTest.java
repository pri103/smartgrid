package com.example.demo.controller;

import com.example.demo.config.DataSeeder;
import com.example.demo.dto.AuthResponse;
import com.example.demo.dto.UserDto;
import com.example.demo.exception.GlobalExceptionHandler;
import com.example.demo.exception.UnauthorizedException;
import com.example.demo.model.Role;
import com.example.demo.security.JwtAuthenticationFilter;
import com.example.demo.security.JwtUtil;
import com.example.demo.security.SecurityConfig;
import com.example.demo.service.AuthService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        controllers = AuthController.class,
        excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = DataSeeder.class)
)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, GlobalExceptionHandler.class})
class AuthControllerWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private JwtUtil jwtUtil;

    @Test
    @DisplayName("@WebMvcTest: register, login, refresh, invalid input 400, invalid token 401, and ADMIN vs USER 403")
    void authEndpoints_webMvcSlice() throws Exception {
        AuthResponse ok = new AuthResponse("access-123", 1L, "alice", "alice@grid.com", Role.USER, "ok");
        ok.setRefreshToken("refresh-456");
        when(authService.register(any())).thenReturn(ok);
        when(authService.refresh("refresh-456")).thenReturn(ok);
        when(authService.refresh("bad")).thenThrow(new UnauthorizedException("Invalid or expired refresh token"));

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"alice\",\"email\":\"alice@grid.com\",\"password\":\"pass123\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").value("access-123"))
                .andExpect(jsonPath("$.refreshToken").value("refresh-456"));

        // Invalid input -> 400
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"\",\"email\":\"not-an-email\",\"password\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        // Refresh without access token -> 200
        mockMvc.perform(post("/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"refresh-456\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("access-123"));

        // Bad refresh token -> 401
        mockMvc.perform(post("/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"bad\"}"))
                .andExpect(status().isUnauthorized());

        // Invalid bearer token -> 401
        when(jwtUtil.isAccessToken("invalid-jwt")).thenReturn(false);
        mockMvc.perform(get("/auth/users")
                        .header("Authorization", "Bearer invalid-jwt"))
                .andExpect(status().isUnauthorized());

        // USER role -> 403
        when(jwtUtil.isAccessToken("user-jwt")).thenReturn(true);
        when(jwtUtil.extractUsername("user-jwt")).thenReturn("alice");
        when(jwtUtil.extractRoles("user-jwt")).thenReturn(List.of("USER"));
        mockMvc.perform(get("/auth/users")
                        .header("Authorization", "Bearer user-jwt"))
                .andExpect(status().isForbidden());

        // ADMIN role -> 200
        when(jwtUtil.isAccessToken("admin-jwt")).thenReturn(true);
        when(jwtUtil.extractUsername("admin-jwt")).thenReturn("admin");
        when(jwtUtil.extractRoles("admin-jwt")).thenReturn(List.of("ADMIN"));
        when(authService.getAllUsers()).thenReturn(List.of(new UserDto(1L, "alice", "alice@grid.com", Role.USER)));
        mockMvc.perform(get("/auth/users")
                        .header("Authorization", "Bearer admin-jwt"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].username").value("alice"));
    }
}
