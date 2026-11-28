package com.example.demo.controller;

import com.example.demo.config.DataSeeder;
import com.example.demo.dto.ForecastResponseDto;
import com.example.demo.dto.MeterReadingDto;
import com.example.demo.exception.GlobalExceptionHandler;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.security.JwtAuthenticationFilter;
import com.example.demo.security.JwtUtil;
import com.example.demo.security.SecurityConfig;
import com.example.demo.service.UsageService;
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

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        controllers = UsageController.class,
        excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = DataSeeder.class)
)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, GlobalExceptionHandler.class})
class UsageControllerWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UsageService usageService;

    @MockitoBean
    private JwtUtil jwtUtil;

    @Test
    @DisplayName("@WebMvcTest: usage ingestion, validation 400, missing meter 404, invalid token 401, and forecast 200")
    void usageEndpoints_webMvcSlice() throws Exception {
        // Invalid token -> 401
        when(jwtUtil.validateToken("bad")).thenReturn(false);
        mockMvc.perform(get("/usage/1/forecast").header("Authorization", "Bearer bad"))
                .andExpect(status().isUnauthorized());

        when(jwtUtil.validateToken("admin-token")).thenReturn(true);
        when(jwtUtil.extractUsername("admin-token")).thenReturn("faculty_admin");
        when(jwtUtil.extractRole("admin-token")).thenReturn("ADMIN");

        // Invalid input -> 400
        mockMvc.perform(post("/usage")
                        .header("Authorization", "Bearer admin-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"meterId\":-1,\"consumption\":-5.0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        // Missing meter -> 404
        when(usageService.recordUsage(any(), eq(1L), eq("ADMIN")))
                .thenThrow(new ResourceNotFoundException("Meter not found with id: 999"));
        mockMvc.perform(post("/usage")
                        .header("Authorization", "Bearer admin-token")
                        .header("X-User-Id", "1")
                        .header("X-User-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"meterId\":999,\"consumption\":25.0}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Meter not found with id: 999"));

        // Valid forecast -> 200
        ForecastResponseDto forecast = new ForecastResponseDto();
        forecast.setMeterId(1L);
        forecast.setForecastDate(LocalDate.now().plusDays(1));
        forecast.setPredictedConsumption(39.2);
        forecast.setSufficientData(true);
        when(usageService.getNextDayForecast(1L, 1L, "ADMIN")).thenReturn(forecast);

        mockMvc.perform(get("/usage/1/forecast")
                        .header("Authorization", "Bearer admin-token")
                        .header("X-User-Id", "1")
                        .header("X-User-Role", "ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.predictedConsumption").value(39.2));

        // Valid usage ingest -> 201
        when(usageService.recordUsage(any(), eq(1L), eq("ADMIN")))
                .thenReturn(new MeterReadingDto(77L, 1L, LocalDateTime.now(), 28.5, 230.0));
        mockMvc.perform(post("/usage")
                        .header("Authorization", "Bearer admin-token")
                        .header("X-User-Id", "1")
                        .header("X-User-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"meterId\":1,\"consumption\":28.5}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(77));
    }
}
