package com.example.demo.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

public class AlertRequest {

    @NotNull(message = "Meter ID cannot be null")
    @Positive(message = "Meter ID must be positive")
    private Long meterId;

    @NotNull(message = "Threshold cannot be null")
    @Positive(message = "Threshold must be greater than zero")
    private Double threshold;

    @NotNull(message = "Actual consumption cannot be null")
    @PositiveOrZero(message = "Actual consumption must be zero or positive")
    private Double actualConsumption;

    private String message;
    private String status;
    private Long usageId;
    private String type;
    private String severity;

    public AlertRequest() {
    }

    public AlertRequest(Long meterId, Double threshold, Double actualConsumption, String message, String status) {
        this.meterId = meterId;
        this.threshold = threshold;
        this.actualConsumption = actualConsumption;
        this.message = message;
        this.status = status;
    }

    public Long getMeterId() { return meterId; }
    public void setMeterId(Long meterId) { this.meterId = meterId; }
    public Double getThreshold() { return threshold; }
    public void setThreshold(Double threshold) { this.threshold = threshold; }
    public Double getActualConsumption() { return actualConsumption; }
    public void setActualConsumption(Double actualConsumption) { this.actualConsumption = actualConsumption; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Long getUsageId() { return usageId; }
    public void setUsageId(Long usageId) { this.usageId = usageId; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }
}
