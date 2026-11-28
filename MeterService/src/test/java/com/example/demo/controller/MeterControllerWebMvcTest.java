package com.example.demo.controller;

import com.example.demo.config.DataSeeder;
import com.example.demo.dto.MeterDto;
import com.example.demo.exception.GlobalExceptionHandler;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.security.JwtAuthenticationFilter;
import com.example.demo.security.JwtUtil;
import com.example.demo.security.SecurityConfig;
import com.example.demo.service.MeterService;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        controllers = MeterController.class,
        excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = DataSeeder.class)
)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, GlobalExceptionHandler.class})
class MeterControllerWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MeterService meterService;

    @MockitoBean
    private JwtUtil jwtUtil;

    @Test
    @DisplayName("@WebMvcTest: enforces 401 invalid token, 403 USER on POST /meters, 400 invalid input, 404 missing meter, and 201 ADMIN create")
    void meterEndpoints_webMvcSlice() throws Exception {
        // Invalid token -> 401
        when(jwtUtil.validateToken("bad-token")).thenReturn(false);
        mockMvc.perform(get("/meters").header("Authorization", "Bearer bad-token"))
                .andExpect(status().isUnauthorized());

        // USER role -> 403 on POST /meters
        when(jwtUtil.validateToken("user-token")).thenReturn(true);
        when(jwtUtil.extractUsername("user-token")).thenReturn("priya");
        when(jwtUtil.extractRole("user-token")).thenReturn("USER");
        mockMvc.perform(post("/meters")
                        .header("Authorization", "Bearer user-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"meterNumber\":\"M999\",\"location\":\"Zone 9\",\"owner\":\"Priya\",\"threshold\":50.0}"))
                .andExpect(status().isForbidden());

        // ADMIN role setup
        when(jwtUtil.validateToken("admin-token")).thenReturn(true);
        when(jwtUtil.extractUsername("admin-token")).thenReturn("faculty_admin");
        when(jwtUtil.extractRole("admin-token")).thenReturn("ADMIN");

        // Invalid input -> 400
        mockMvc.perform(post("/meters")
                        .header("Authorization", "Bearer admin-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"meterNumber\":\"\",\"location\":\"\",\"owner\":\"\",\"threshold\":-5}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        // Missing meter -> 404
        when(meterService.getMeterById(999L, null, null))
                .thenThrow(new ResourceNotFoundException("Meter not found with id: 999"));
        mockMvc.perform(get("/meters/999").header("Authorization", "Bearer admin-token"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Meter not found with id: 999"));

        // Valid ADMIN create -> 201
        when(meterService.registerMeter(any()))
                .thenReturn(new MeterDto(10L, "M999", "Zone 9", "Priya", "ACTIVE", 50.0, 4L));
        mockMvc.perform(post("/meters")
                        .header("Authorization", "Bearer admin-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"meterNumber\":\"M999\",\"location\":\"Zone 9\",\"owner\":\"Priya\",\"threshold\":50.0}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.meterId").value(10))
                .andExpect(jsonPath("$.meterCode").value("M999"));
    }
}
