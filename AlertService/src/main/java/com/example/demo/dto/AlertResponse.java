package com.example.demo.dto;

import java.time.LocalDateTime;

public class AlertResponse {
    private Long id;
    private Long meterId;
    private Double threshold;
    private Double actualConsumption;
    private String message;
    private String status;
    private LocalDateTime createdAt;
    private String resolutionNotes;
    private LocalDateTime resolvedAt;
    private Long usageId;
    private String type;
    private String severity;

    public AlertResponse() {
    }

    public AlertResponse(Long id, Long meterId, Double threshold, Double actualConsumption, String message,
                         String status, LocalDateTime createdAt, String resolutionNotes, LocalDateTime resolvedAt) {
        this(id, meterId, threshold, actualConsumption, message, status, createdAt, resolutionNotes, resolvedAt, null, null, null);
    }

    public AlertResponse(Long id, Long meterId, Double threshold, Double actualConsumption, String message,
                         String status, LocalDateTime createdAt, String resolutionNotes, LocalDateTime resolvedAt,
                         Long usageId, String type, String severity) {
        this.id = id;
        this.meterId = meterId;
        this.threshold = threshold;
        this.actualConsumption = actualConsumption;
        this.message = message;
        this.status = status;
        this.createdAt = createdAt;
        this.resolutionNotes = resolutionNotes;
        this.resolvedAt = resolvedAt;
        this.usageId = usageId;
        this.type = type;
        this.severity = severity;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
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
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public String getResolutionNotes() { return resolutionNotes; }
    public void setResolutionNotes(String resolutionNotes) { this.resolutionNotes = resolutionNotes; }
    public LocalDateTime getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(LocalDateTime resolvedAt) { this.resolvedAt = resolvedAt; }
    public Long getUsageId() { return usageId; }
    public void setUsageId(Long usageId) { this.usageId = usageId; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }
}
