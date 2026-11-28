package com.example.demo.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "threshold_configs")
public class ThresholdConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "meter_id", nullable = false, unique = true)
    private Long meterId;

    @Column(name = "max_consumption_kwh", nullable = false)
    private Double maxConsumptionKwh;

    @Column(name = "updated_by")
    private String updatedBy;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    public ThresholdConfig() {
    }

    public ThresholdConfig(Long meterId, Double maxConsumptionKwh, String updatedBy) {
        this.meterId = meterId;
        this.maxConsumptionKwh = maxConsumptionKwh;
        this.updatedBy = updatedBy;
        this.updatedAt = LocalDateTime.now();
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
