package com.example.demo.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "usage_records", indexes = {
        @Index(name = "idx_usage_meter_id", columnList = "meter_id"),
        @Index(name = "idx_usage_timestamp", columnList = "timestamp"),
        @Index(name = "idx_usage_meter_time", columnList = "meter_id, timestamp DESC")
})
public class UsageRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "meter_id", nullable = false)
    private Long meterId;

    @Column(nullable = false)
    private LocalDateTime timestamp;

    @Column(nullable = false)
    private Double consumption;

    @Column
    private Double voltage;

    public UsageRecord() {
    }

    public UsageRecord(Long meterId, LocalDateTime timestamp, Double consumption) {
        this(meterId, timestamp, consumption, null);
    }

    public UsageRecord(Long meterId, LocalDateTime timestamp, Double consumption, Double voltage) {
        this.meterId = meterId;
        this.timestamp = (timestamp != null) ? timestamp : LocalDateTime.now();
        this.consumption = consumption;
        this.voltage = voltage;
    }

    @PrePersist
    protected void onCreate() {
        if (this.timestamp == null) {
            this.timestamp = LocalDateTime.now();
        }
        if (this.voltage == null) {
            this.voltage = 230.0;
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getMeterId() { return meterId; }
    public void setMeterId(Long meterId) { this.meterId = meterId; }
    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
    public Double getConsumption() { return consumption; }
    public void setConsumption(Double consumption) { this.consumption = consumption; }
    public Double getVoltage() { return voltage; }
    public void setVoltage(Double voltage) { this.voltage = voltage; }
}
