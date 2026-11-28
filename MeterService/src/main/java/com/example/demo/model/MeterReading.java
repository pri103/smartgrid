package com.example.demo.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "meter_readings")
public class MeterReading {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "meter_id", nullable = false)
    private Long meterId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "meter_id",
            referencedColumnName = "meter_id",
            insertable = false,
            updatable = false,
            foreignKey = @ForeignKey(name = "fk_meter_readings_meter")
    )
    @JsonIgnore
    private Meter meter;

    @Column(nullable = false)
    private LocalDateTime timestamp;

    @Column(nullable = false)
    private Double consumption;

    public MeterReading() {
    }

    public MeterReading(Long meterId, LocalDateTime timestamp, Double consumption) {
        this.meterId = meterId;
        this.timestamp = (timestamp != null) ? timestamp : LocalDateTime.now();
        this.consumption = consumption;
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

    public Meter getMeter() {
        return meter;
    }

    public void setMeter(Meter meter) {
        this.meter = meter;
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
