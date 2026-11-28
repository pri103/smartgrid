package com.example.demo.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import java.time.LocalDateTime;

public class UsageRequest {

    @NotNull(message = "Meter ID cannot be null")
    @Positive(message = "Meter ID must be positive")
    private Long meterId;

    @NotNull(message = "Consumption cannot be null")
    @PositiveOrZero(message = "Consumption must be greater than or equal to 0")
    private Double consumption;

    private LocalDateTime timestamp;

    public UsageRequest() {
    }

    public UsageRequest(Long meterId, Double consumption, LocalDateTime timestamp) {
        this.meterId = meterId;
        this.consumption = consumption;
        this.timestamp = timestamp;
    }

    public Long getMeterId() { return meterId; }
    public void setMeterId(Long meterId) { this.meterId = meterId; }
    public Double getConsumption() { return consumption; }
    public void setConsumption(Double consumption) { this.consumption = consumption; }
    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
}
