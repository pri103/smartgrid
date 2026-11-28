package com.example.demo.controller;

import com.example.demo.dto.AnomalyDto;
import com.example.demo.dto.AnomalyReportDto;
import com.example.demo.dto.DashboardSummaryDto;
import com.example.demo.dto.ForecastResponseDto;
import com.example.demo.dto.MeterReadingDto;
import com.example.demo.dto.UsageRequest;
import com.example.demo.dto.UsageResponse;
import com.example.demo.service.UsageService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/usage")
public class UsageController {

    private final UsageService usageService;

    @Value("${server.port:8083}")
    private String serverPort;

    @Value("${spring.application.name:USAGE-SERVICE}")
    private String appName;

    public UsageController(UsageService usageService) {
        this.usageService = usageService;
    }

    @GetMapping("/instance-info")
    public ResponseEntity<Map<String, String>> getInstanceInfo() {
        return ResponseEntity.ok(Map.of("service", appName, "port", serverPort));
    }

    @PostMapping
    public ResponseEntity<MeterReadingDto> recordUsage(
            @Valid @RequestBody UsageRequest request,
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        return ResponseEntity.status(HttpStatus.CREATED).body(usageService.recordUsage(request, userId, role));
    }

    @GetMapping("/dashboard")
    public ResponseEntity<DashboardSummaryDto> getDashboardSummary(
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        return ResponseEntity.ok(usageService.getDashboardSummary(userId, role));
    }

    @GetMapping("/all")
    public ResponseEntity<List<MeterReadingDto>> getAllUsage(
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        return ResponseEntity.ok(usageService.getAllReadings(userId, role));
    }

    @GetMapping("/anomalies")
    public ResponseEntity<List<AnomalyDto>> getAllAnomalies(
            @RequestParam(required = false) Long meterId,
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        return ResponseEntity.ok(usageService.getAllAnomalies(meterId, userId, role));
    }

    @GetMapping("/{meterId}/anomalies")
    public ResponseEntity<AnomalyReportDto> getAnomaliesForMeter(
            @PathVariable Long meterId,
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        return ResponseEntity.ok(usageService.getAnomaliesForMeter(meterId, userId, role));
    }

    @GetMapping("/{meterId}/forecast")
    public ResponseEntity<ForecastResponseDto> getNextDayForecast(
            @PathVariable Long meterId,
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        return ResponseEntity.ok(usageService.getNextDayForecast(meterId, userId, role));
    }

    @GetMapping("/{meterId}")
    public ResponseEntity<List<MeterReadingDto>> getUsageByMeter(
            @PathVariable Long meterId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        return ResponseEntity.ok(usageService.getReadingsForMeter(meterId, from, to, userId, role));
    }

    @GetMapping("/{meterId}/readings")
    public ResponseEntity<List<MeterReadingDto>> getReadingsForMeter(
            @PathVariable Long meterId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        return ResponseEntity.ok(usageService.getReadingsForMeter(meterId, from, to, userId, role));
    }

    @GetMapping("/{meterId}/daily")
    public ResponseEntity<UsageResponse> getDailyUsage(
            @PathVariable Long meterId,
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        return ResponseEntity.ok(usageService.getDailyUsage(meterId, userId, role));
    }

    @GetMapping("/{meterId}/weekly")
    public ResponseEntity<UsageResponse> getWeeklyUsage(
            @PathVariable Long meterId,
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        return ResponseEntity.ok(usageService.getWeeklyUsage(meterId, userId, role));
    }

    @GetMapping("/{meterId}/monthly")
    public ResponseEntity<UsageResponse> getMonthlyUsage(
            @PathVariable Long meterId,
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        return ResponseEntity.ok(usageService.getMonthlyUsage(meterId, userId, role));
    }

    @GetMapping("/{meterId}/summary")
    public ResponseEntity<UsageResponse> getSummary(
            @PathVariable Long meterId,
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        return ResponseEntity.ok(usageService.getSummary(meterId, userId, role));
    }

    @GetMapping("/{meterId}/report")
    public ResponseEntity<UsageResponse> getReport(
            @PathVariable Long meterId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        String label = (from != null && to != null) ? "CUSTOM RANGE" : "SUMMARY (All-Time)";
        return ResponseEntity.ok(usageService.getUsageReport(meterId, label, from, to, userId, role));
    }
}
