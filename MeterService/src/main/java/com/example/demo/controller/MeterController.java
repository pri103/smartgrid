package com.example.demo.controller;

import com.example.demo.dto.AssignBatchRequest;
import com.example.demo.dto.AssignMeterRequest;
import com.example.demo.dto.MeterDto;
import com.example.demo.dto.MeterReadingDto;
import com.example.demo.dto.MeterReadingRequest;
import com.example.demo.dto.MeterRequest;
import com.example.demo.dto.MeterUpdateRequest;
import com.example.demo.dto.UpdateStatusRequest;
import com.example.demo.service.MeterService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/meters")
public class MeterController {

    private final MeterService meterService;

    @Value("${server.port:8082}")
    private String serverPort;

    @Value("${spring.application.name:METER-SERVICE}")
    private String appName;

    public MeterController(MeterService meterService) {
        this.meterService = meterService;
    }

    @GetMapping("/instance-info")
    public ResponseEntity<Map<String, String>> getInstanceInfo() {
        return ResponseEntity.ok(Map.of("service", appName, "port", serverPort));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<MeterDto> registerMeter(@Valid @RequestBody MeterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(meterService.registerMeter(request));
    }

    @GetMapping
    public ResponseEntity<List<MeterDto>> getAllMeters(
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        return ResponseEntity.ok(meterService.getAllMeters(userId, role));
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<MeterDto>> getMetersByUserId(@PathVariable Long userId) {
        return ResponseEntity.ok(meterService.getMetersByUserId(userId));
    }

    @GetMapping("/summary")
    public ResponseEntity<Map<String, Object>> getMeterSummary(
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        return ResponseEntity.ok(meterService.getMeterStats(userId, role));
    }

    @GetMapping("/{id}")
    public ResponseEntity<MeterDto> getMeterById(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        return ResponseEntity.ok(meterService.getMeterById(id, userId, role));
    }

    @PutMapping("/{id}/assign")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<MeterDto> assignMeter(@PathVariable Long id, @Valid @RequestBody AssignMeterRequest request) {
        return ResponseEntity.ok(meterService.assignMeter(id, request.getUserId(), request.getOwner()));
    }

    @PostMapping("/assign-batch")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<MeterDto>> assignBatch(@Valid @RequestBody AssignBatchRequest request) {
        return ResponseEntity.ok(meterService.assignBatchMeters(request.getUserId(), request.getOwner(), request.getMeterIds()));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<MeterDto> updateMeterStatus(@PathVariable Long id, @Valid @RequestBody UpdateStatusRequest request) {
        return ResponseEntity.ok(meterService.updateMeterStatus(id, request.getStatus()));
    }

    @GetMapping("/number/{meterNumber}")
    public ResponseEntity<MeterDto> getMeterByNumber(@PathVariable String meterNumber) {
        return ResponseEntity.ok(meterService.getMeterByNumber(meterNumber));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<MeterDto> updateMeter(@PathVariable Long id, @Valid @RequestBody MeterUpdateRequest request) {
        return ResponseEntity.ok(meterService.updateMeter(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteMeter(@PathVariable Long id) {
        meterService.deleteMeter(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{meterId}/readings")
    public ResponseEntity<MeterReadingDto> addReading(
            @PathVariable Long meterId,
            @Valid @RequestBody MeterReadingRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(meterService.recordReading(meterId, request));
    }

    @GetMapping("/{meterId}/readings")
    public ResponseEntity<List<MeterReadingDto>> getReadingsForMeter(
            @PathVariable Long meterId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        meterService.getMeterById(meterId, userId, role);
        return ResponseEntity.ok(meterService.getReadingsForMeterWithRange(meterId, from, to));
    }

    @GetMapping("/readings")
    public ResponseEntity<List<MeterReadingDto>> getAllReadings() {
        return ResponseEntity.ok(meterService.getAllReadings());
    }
}
