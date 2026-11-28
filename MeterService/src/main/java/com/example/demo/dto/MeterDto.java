package com.example.demo.dto;

import java.time.LocalDate;

public class MeterDto {
    private Long meterId;
    private String meterNumber;
    private String location;
    private String owner;
    private String status;
    private Double threshold;
    private Long userId;
    private LocalDate installedDate;

    public MeterDto() {
    }

    public MeterDto(Long meterId, String meterNumber, String location, String owner, String status, Double threshold, Long userId) {
        this(meterId, meterNumber, location, owner, status, threshold, userId, null);
    }

    public MeterDto(Long meterId, String meterNumber, String location, String owner, String status, Double threshold, Long userId, LocalDate installedDate) {
        this.meterId = meterId;
        this.meterNumber = meterNumber;
        this.location = location;
        this.owner = owner;
        this.status = status;
        this.threshold = threshold;
        this.userId = userId;
        this.installedDate = installedDate;
    }

    public Long getMeterId() { return meterId; }
    public void setMeterId(Long meterId) { this.meterId = meterId; }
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
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public LocalDate getInstalledDate() { return installedDate; }
    public void setInstalledDate(LocalDate installedDate) { this.installedDate = installedDate; }
}
