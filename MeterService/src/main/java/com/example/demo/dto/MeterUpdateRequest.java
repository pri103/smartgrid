package com.example.demo.dto;

import jakarta.validation.constraints.Positive;

public class MeterUpdateRequest {
    private String meterNumber;
    private String location;
    private String owner;
    private String status;

    @Positive(message = "Threshold must be greater than zero")
    private Double threshold;

    private Long userId;

    public MeterUpdateRequest() {
    }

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
}
