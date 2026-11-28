package com.example.demo.controller;

import com.example.demo.dto.AnomalyDto;
import com.example.demo.dto.AnomalyReportDto;
import com.example.demo.dto.ForecastResponseDto;
import com.example.demo.dto.UsageResponse;
import com.example.demo.exception.GlobalExceptionHandler;
import com.example.demo.service.UsageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class UsageControllerAnalyticsTest {

    private MockMvc mockMvc;

    @Mock
    private UsageService usageService;

    @InjectMocks
    private UsageController usageController;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(usageController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("GET /usage/{meterId}/forecast returns next-day forecast")
    void getNextDayForecast_returns200() throws Exception {
        ForecastResponseDto dto = new ForecastResponseDto();
        dto.setMeterId(1L);
        dto.setMeterNumber("M001");
        dto.setForecastDate(LocalDate.now().plusDays(1));
        dto.setPredictedConsumption(44.5);
        dto.setSufficientData(true);
        dto.setMethod("WEIGHTED_MOVING_AVERAGE_WITH_LINEAR_TREND");

        when(usageService.getNextDayForecast(1L, 14L, "USER")).thenReturn(dto);

        mockMvc.perform(get("/usage/1/forecast")
                        .header("X-User-Id", "14")
                        .header("X-User-Role", "USER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.meterId", is(1)))
                .andExpect(jsonPath("$.predictedConsumption", is(44.5)))
                .andExpect(jsonPath("$.predictedKwh", is(44.5)))
                .andExpect(jsonPath("$.sufficientData", is(true)));
    }

    @Test
    @DisplayName("GET /usage/anomalies and /usage/{meterId}/anomalies return anomaly analytics")
    void getAnomalies_returns200() throws Exception {
        AnomalyDto anomaly = new AnomalyDto(10L, 1L, "M001", "SPIKE", "HIGH",
                45.0, 230.0, 50.0, 20.0, 2.0, 3.5, "Spike detected", LocalDateTime.now());
        AnomalyReportDto report = new AnomalyReportDto(1L, "M001", 6, 1, true, 20.0, 2.0, List.of(anomaly));

        when(usageService.getAllAnomalies(null, 1L, "ADMIN")).thenReturn(List.of(anomaly));
        when(usageService.getAnomaliesForMeter(1L, 1L, "ADMIN")).thenReturn(report);

        mockMvc.perform(get("/usage/anomalies")
                        .header("X-User-Id", "1")
                        .header("X-User-Role", "ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].type", is("SPIKE")));

        mockMvc.perform(get("/usage/1/anomalies")
                        .header("X-User-Id", "1")
                        .header("X-User-Role", "ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.anomalyCount", is(1)))
                .andExpect(jsonPath("$.sufficientHistoricalData", is(true)));
    }

    @Test
    @DisplayName("GET /usage/{meterId}/daily and /monthly preserve UsageResponse contract")
    void dailyAndMonthlyReports_return200() throws Exception {
        UsageResponse daily = new UsageResponse(1L, "DAILY (Last 24 Hours)", 2, 70.0, 35.0, 40.0, 30.0, List.of());
        UsageResponse monthly = new UsageResponse(1L, "MONTHLY (Last 30 Days)", 5, 180.0, 36.0, 45.0, 25.0, List.of());

        when(usageService.getDailyUsage(1L, 1L, "ADMIN")).thenReturn(daily);
        when(usageService.getMonthlyUsage(1L, 1L, "ADMIN")).thenReturn(monthly);

        mockMvc.perform(get("/usage/1/daily")
                        .header("X-User-Id", "1")
                        .header("X-User-Role", "ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalConsumption", is(70.0)));

        mockMvc.perform(get("/usage/1/monthly")
                        .header("X-User-Id", "1")
                        .header("X-User-Role", "ADMIN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalConsumption", is(180.0)));
    }
}
