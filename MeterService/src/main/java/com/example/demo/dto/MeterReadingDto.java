package com.example.demo.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDateTime;

public class MeterReadingDto {
    private Long id;
    private Long meterId;
    private LocalDateTime timestamp;
    @JsonAlias("kwh")
    private Double consumption;

    public MeterReadingDto() {
    }

    public MeterReadingDto(Long id, Long meterId, LocalDateTime timestamp, Double consumption) {
        this.id = id;
        this.meterId = meterId;
        this.timestamp = timestamp;
        this.consumption = consumption;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getMeterId() { return meterId; }
    public void setMeterId(Long meterId) { this.meterId = meterId; }
    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
    public Double getConsumption() { return consumption; }
    public void setConsumption(Double consumption) { this.consumption = consumption; }

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    public Double getKwh() { return consumption; }
}
