package com.example.demo.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.time.LocalDateTime;

public class MeterReadingRequest {

    private Long meterId; // Optional in body if passed in URL path

    private LocalDateTime timestamp; // Defaults to now if null

    @JsonAlias("kwh")
    @NotNull(message = "Consumption cannot be null")
    @PositiveOrZero(message = "Consumption must be greater than or equal to 0")
    private Double consumption;

    public MeterReadingRequest() {
    }

    public MeterReadingRequest(Long meterId, LocalDateTime timestamp, Double consumption) {
        this.meterId = meterId;
        this.timestamp = timestamp;
        this.consumption = consumption;
    }

    public Long getMeterId() {
        return meterId;
    }

    public void setMeterId(Long meterId) {
        this.meterId = meterId;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }

    public Double getConsumption() {
        return consumption;
    }

    public void setConsumption(Double consumption) {
        this.consumption = consumption;
    }
}
