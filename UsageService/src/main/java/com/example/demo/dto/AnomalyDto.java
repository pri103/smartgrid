package com.example.demo.dto;

import java.time.LocalDateTime;

public class AnomalyDto {

    private Long usageId;
    private Long meterId;
    private String meterNumber;
    private String type; // OVERLOAD, SPIKE, LOW_VOLTAGE, TAMPER
    private String severity; // LOW, MEDIUM, HIGH, CRITICAL
    private Double consumption;
    private Double voltage;
    private Double threshold;
    private Double recentAverage;
    private Double standardDeviation;
    private Double zScore;
    private String message;
    private LocalDateTime timestamp;

    public AnomalyDto() {
    }

    public AnomalyDto(Long usageId, Long meterId, String meterNumber, String type, String severity,
                      Double consumption, Double voltage, Double threshold, Double recentAverage,
                      Double standardDeviation, Double zScore, String message, LocalDateTime timestamp) {
        this.usageId = usageId;
        this.meterId = meterId;
        this.meterNumber = meterNumber;
        this.type = type;
        this.severity = severity;
        this.consumption = consumption;
        this.voltage = voltage;
        this.threshold = threshold;
        this.recentAverage = recentAverage;
        this.standardDeviation = standardDeviation;
        this.zScore = zScore;
        this.message = message;
        this.timestamp = timestamp;
    }

    public Long getUsageId() { return usageId; }
    public void setUsageId(Long usageId) { this.usageId = usageId; }
    public Long getMeterId() { return meterId; }
    public void setMeterId(Long meterId) { this.meterId = meterId; }
    public String getMeterNumber() { return meterNumber; }
    public void setMeterNumber(String meterNumber) { this.meterNumber = meterNumber; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }
    public Double getConsumption() { return consumption; }
    public void setConsumption(Double consumption) { this.consumption = consumption; }
    public Double getVoltage() { return voltage; }
    public void setVoltage(Double voltage) { this.voltage = voltage; }
    public Double getThreshold() { return threshold; }
    public void setThreshold(Double threshold) { this.threshold = threshold; }
    public Double getRecentAverage() { return recentAverage; }
    public void setRecentAverage(Double recentAverage) { this.recentAverage = recentAverage; }
    public Double getStandardDeviation() { return standardDeviation; }
    public void setStandardDeviation(Double standardDeviation) { this.standardDeviation = standardDeviation; }
    public Double getzScore() { return zScore; }
    public void setzScore(Double zScore) { this.zScore = zScore; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
}
