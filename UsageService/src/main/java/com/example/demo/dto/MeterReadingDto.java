package com.example.demo.dto;

import java.time.LocalDateTime;

public class MeterReadingDto {

    private Long id;
    private Long meterId;
    private LocalDateTime timestamp;
    private Double consumption;
    private Double voltage;

    public MeterReadingDto() {
    }

    public MeterReadingDto(Long id, Long meterId, LocalDateTime timestamp, Double consumption) {
        this(id, meterId, timestamp, consumption, null);
    }

    public MeterReadingDto(Long id, Long meterId, LocalDateTime timestamp, Double consumption, Double voltage) {
        this.id = id;
        this.meterId = meterId;
        this.timestamp = timestamp;
        this.consumption = consumption;
        this.voltage = voltage;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public Double getVoltage() {
        return voltage;
    }

    public void setVoltage(Double voltage) {
        this.voltage = voltage;
    }
}
