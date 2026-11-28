package com.example.demo.controller;

import com.example.demo.dto.AlertRequest;
import com.example.demo.dto.AlertResponse;
import com.example.demo.dto.ResolveAlertRequest;
import com.example.demo.dto.ThresholdConfigDto;
import com.example.demo.dto.ThresholdConfigRequest;
import com.example.demo.service.AlertService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/alerts")
public class AlertController {

    private final AlertService alertService;

    @Value("${server.port:8084}")
    private String serverPort;

    @Value("${spring.application.name:ALERT-SERVICE}")
    private String appName;

    public AlertController(AlertService alertService) {
        this.alertService = alertService;
    }

    @GetMapping("/instance-info")
    public ResponseEntity<Map<String, String>> getInstanceInfo() {
        return ResponseEntity.ok(Map.of("service", appName, "port", serverPort));
    }

    @PostMapping
    public ResponseEntity<AlertResponse> createAlert(@Valid @RequestBody AlertRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(alertService.createAlert(request));
    }

    @GetMapping
    public ResponseEntity<List<AlertResponse>> getAllAlerts(
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        return ResponseEntity.ok(alertService.getAllAlerts(userId, role));
    }

    @GetMapping("/{id}")
    public ResponseEntity<AlertResponse> getAlertById(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        return ResponseEntity.ok(alertService.getAlertById(id, userId, role));
    }

    @GetMapping("/meter/{meterId}")
    public ResponseEntity<List<AlertResponse>> getAlertsByMeterId(
            @PathVariable Long meterId,
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        return ResponseEntity.ok(alertService.getAlertsByMeterId(meterId, userId, role));
    }

    @GetMapping("/status/{status}")
    public ResponseEntity<List<AlertResponse>> getAlertsByStatus(@PathVariable String status) {
        return ResponseEntity.ok(alertService.getAlertsByStatus(status));
    }

    @PutMapping("/{id}/acknowledge")
    public ResponseEntity<AlertResponse> acknowledgeAlert(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        return ResponseEntity.ok(alertService.acknowledgeAlert(id, userId, role));
    }

    @PutMapping("/{id}/resolve")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACILITY_MANAGER')")
    public ResponseEntity<AlertResponse> resolveAlert(
            @PathVariable Long id,
            @RequestBody(required = false) ResolveAlertRequest body,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        String notes = (body != null) ? body.getResolutionNotes() : null;
        return ResponseEntity.ok(alertService.resolveAlert(id, notes, role));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteAlert(@PathVariable Long id) {
        alertService.deleteAlert(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/thresholds")
    public ResponseEntity<List<ThresholdConfigDto>> getAllThresholds() {
        return ResponseEntity.ok(alertService.getAllThresholds());
    }

    @GetMapping("/thresholds/{meterId}")
    public ResponseEntity<ThresholdConfigDto> getThresholdByMeterId(@PathVariable Long meterId) {
        return ResponseEntity.ok(alertService.getThresholdByMeterId(meterId));
    }

    @PutMapping("/thresholds/{meterId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACILITY_MANAGER')")
    public ResponseEntity<ThresholdConfigDto> upsertThreshold(
            @PathVariable Long meterId,
            @Valid @RequestBody ThresholdConfigRequest request,
            @RequestHeader(value = "X-User-Name", required = false) String username) {
        return ResponseEntity.ok(alertService.upsertThreshold(meterId, request, username));
    }
}
