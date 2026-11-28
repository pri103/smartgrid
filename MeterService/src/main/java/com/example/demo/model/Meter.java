package com.example.demo.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "meters")
public class Meter {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "meter_id")
    private Long meterId;
 
    @Column(name = "meter_number", nullable = false, unique = true)
    private String meterNumber;

    @Column(nullable = false)
    private String location;

    @Column(nullable = false)
    private String owner;

    @Column(nullable = false)
    private String status = "ACTIVE";

    @Column(nullable = false)
    private Double threshold = 50.0;

    @Column(name = "installed_date")
    private LocalDate installedDate;

    @Column(name = "user_id")
    private Long userId;

    @OneToMany(mappedBy = "meter", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @JsonIgnore
    private List<MeterReading> readings = new ArrayList<>();

    public Meter() {
    }

    public Meter(String meterNumber, String location, String owner, String status) {
        this.meterNumber = meterNumber;
        this.location = location;
        this.owner = owner;
        this.status = (status != null && !status.isBlank()) ? status : "ACTIVE";
        this.threshold = 50.0;
        this.installedDate = LocalDate.now();
    }

    public Meter(String meterNumber, String location, String owner, String status, Double threshold) {
        this(meterNumber, location, owner, status, threshold, null);
    }

    public Meter(String meterNumber, String location, String owner, String status, Double threshold, Long userId) {
        this.meterNumber = meterNumber;
        this.location = location;
        this.owner = owner;
        this.status = (status != null && !status.isBlank()) ? status : "ACTIVE";
        this.threshold = (threshold != null && threshold > 0) ? threshold : 50.0;
        this.userId = userId;
        this.installedDate = LocalDate.now();
    }

    @PrePersist
    protected void onCreate() {
        if (this.status == null || this.status.isBlank()) {
            this.status = "ACTIVE";
        }
        if (this.threshold == null || this.threshold <= 0) {
            this.threshold = 50.0;
        }
        if (this.installedDate == null) {
            this.installedDate = LocalDate.now();
        }
    }

    public Long getMeterId() { return meterId; }
    public void setMeterId(Long meterId) { this.meterId = meterId; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getMeterNumber() { return meterNumber; }
    public void setMeterNumber(String meterNumber) { this.meterNumber = meterNumber; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public String getOwner() { return owner; }
    public void setOwner(String owner) { this.owner = owner; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Double getThreshold() { return threshold; }
    public void setThreshold(Double threshold) { this.threshold = threshold; }
    public LocalDate getInstalledDate() { return installedDate; }
    public void setInstalledDate(LocalDate installedDate) { this.installedDate = installedDate; }
    public List<MeterReading> getReadings() { return readings; }
    public void setReadings(List<MeterReading> readings) { this.readings = readings; }
}
