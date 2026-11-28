package com.example.demo.dto;

import java.time.LocalDateTime;

public class ThresholdConfigDto {
    private Long id;
    private Long meterId;
    private Double maxConsumptionKwh;
    private String updatedBy;
    private LocalDateTime updatedAt;

    public ThresholdConfigDto() {
    }

    public ThresholdConfigDto(Long id, Long meterId, Double maxConsumptionKwh, String updatedBy, LocalDateTime updatedAt) {
        this.id = id;
        this.meterId = meterId;
        this.maxConsumptionKwh = maxConsumptionKwh;
        this.updatedBy = updatedBy;
        this.updatedAt = updatedAt;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getMeterId() { return meterId; }
    public void setMeterId(Long meterId) { this.meterId = meterId; }
    public Double getMaxConsumptionKwh() { return maxConsumptionKwh; }
    public void setMaxConsumptionKwh(Double maxConsumptionKwh) { this.maxConsumptionKwh = maxConsumptionKwh; }
    public String getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(String updatedBy) { this.updatedBy = updatedBy; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
