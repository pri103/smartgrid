package com.example.demo.client;

import com.example.demo.dto.AlertRequestDto;
import com.example.demo.dto.AlertResponseDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

@Component
public class AlertClientFallbackFactory implements FallbackFactory<AlertClient> {

    private static final Logger log = LoggerFactory.getLogger(AlertClientFallbackFactory.class);

    @Override
    public AlertClient create(Throwable cause) {
        return new AlertClient() {
            @Override
            public AlertResponseDto createAlert(AlertRequestDto request) {
                log.warn("Circuit breaker fallback for ALERT-SERVICE createAlert(meterId={}): {}",
                        request.getMeterId(), cause.getMessage());
                AlertResponseDto fallback = new AlertResponseDto(
                        null,
                        request.getMeterId(),
                        request.getThreshold(),
                        request.getActualConsumption(),
                        "Alert deferred (ALERT-SERVICE unavailable): " + request.getMessage(),
                        "DEFERRED",
                        LocalDateTime.now()
                );
                fallback.setUsageId(request.getUsageId());
                fallback.setType(request.getType());
                fallback.setSeverity(request.getSeverity());
                return fallback;
            }

            @Override
            public List<AlertResponseDto> getAllAlerts() {
                log.warn("Circuit breaker fallback for ALERT-SERVICE getAllAlerts(): {}", cause.getMessage());
                return Collections.emptyList();
            }

            @Override
            public List<AlertResponseDto> getAlertsByStatus(String status) {
                log.warn("Circuit breaker fallback for ALERT-SERVICE getAlertsByStatus({}): {}", status, cause.getMessage());
                return Collections.emptyList();
            }
        };
    }
}
