package com.example.demo.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDateTime;
import java.util.List;

public class MeterReadingDto {

    private Long id;
    private Long meterId;
    private LocalDateTime timestamp;
    @JsonAlias("kwh")
    private Double consumption;
    private Double voltage;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Boolean anomalyDetected;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private List<AnomalyDto> anomalies;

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

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    public Double getKwh() {
        return consumption;
    }

    public Double getVoltage() {
        return voltage;
    }

    public void setVoltage(Double voltage) {
        this.voltage = voltage;
    }

    public Boolean getAnomalyDetected() {
        return anomalyDetected;
    }

    public void setAnomalyDetected(Boolean anomalyDetected) {
        this.anomalyDetected = anomalyDetected;
    }

    public List<AnomalyDto> getAnomalies() {
        return anomalies;
    }

    public void setAnomalies(List<AnomalyDto> anomalies) {
        this.anomalies = anomalies;
    }
}
