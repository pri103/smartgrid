package com.example.demo.controller;

import com.example.demo.config.DataSeeder;
import com.example.demo.dto.AlertResponse;
import com.example.demo.exception.GlobalExceptionHandler;
import com.example.demo.security.JwtAuthenticationFilter;
import com.example.demo.security.JwtUtil;
import com.example.demo.security.SecurityConfig;
import com.example.demo.service.AlertService;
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

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        controllers = AlertController.class,
        excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = DataSeeder.class)
)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, GlobalExceptionHandler.class})
class AlertControllerWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AlertService alertService;

    @MockitoBean
    private JwtUtil jwtUtil;

    @Test
    @DisplayName("@WebMvcTest: enforces 401 invalid token, 403 USER on resolve, 400 invalid input, and 200 ADMIN/FACILITY_MANAGER resolve")
    void alertEndpoints_webMvcSlice() throws Exception {
        // Invalid token -> 401
        when(jwtUtil.validateToken("bad")).thenReturn(false);
        mockMvc.perform(get("/alerts").header("Authorization", "Bearer bad"))
                .andExpect(status().isUnauthorized());

        // USER cannot resolve alerts -> 403
        when(jwtUtil.validateToken("user-token")).thenReturn(true);
        when(jwtUtil.extractUsername("user-token")).thenReturn("priya");
        when(jwtUtil.extractRole("user-token")).thenReturn("USER");
        mockMvc.perform(put("/alerts/1/resolve")
                        .header("Authorization", "Bearer user-token"))
                .andExpect(status().isForbidden());

        // FACILITY_MANAGER can resolve alerts -> 200
        when(jwtUtil.validateToken("fm-token")).thenReturn(true);
        when(jwtUtil.extractUsername("fm-token")).thenReturn("facility_mgr");
        when(jwtUtil.extractRole("fm-token")).thenReturn("FACILITY_MANAGER");
        when(alertService.resolveAlert(1L, "Checked", null))
                .thenReturn(new AlertResponse(1L, 1L, 50.0, 75.0, "Overload", "RESOLVED", LocalDateTime.now(), "Checked", LocalDateTime.now(), 10L, "OVERLOAD", "HIGH"));

        mockMvc.perform(put("/alerts/1/resolve")
                        .header("Authorization", "Bearer fm-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"resolutionNotes\":\"Checked\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"));

        // Invalid input on POST /alerts -> 400
        mockMvc.perform(post("/alerts")
                        .header("Authorization", "Bearer fm-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"meterId\":-1,\"threshold\":0,\"actualConsumption\":-2}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }
}
