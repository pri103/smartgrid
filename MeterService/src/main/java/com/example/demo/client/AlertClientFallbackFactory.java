package com.example.demo.client;

import com.example.demo.dto.AlertDto;
import com.example.demo.dto.AlertRequestDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class AlertClientFallbackFactory implements FallbackFactory<AlertClient> {

    private static final Logger log = LoggerFactory.getLogger(AlertClientFallbackFactory.class);

    @Override
    public AlertClient create(Throwable cause) {
        return request -> {
            log.warn("Circuit breaker fallback for ALERT-SERVICE while creating alert for meter {}: {}",
                    request.getMeterId(), cause.getMessage());
            AlertDto fallback = new AlertDto(
                    null,
                    request.getMeterId(),
                    request.getThreshold(),
                    request.getActualConsumption(),
                    "Alert queued/skipped (ALERT-SERVICE unavailable): " + request.getMessage(),
                    "DEFERRED",
                    LocalDateTime.now()
            );
            fallback.setUsageId(request.getUsageId());
            fallback.setType(request.getType());
            fallback.setSeverity(request.getSeverity());
            return fallback;
        };
    }
}
