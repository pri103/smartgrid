package com.example.demo.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

import java.time.LocalDate;

public class MeterRequest {

    @JsonAlias("meterCode")
    @NotBlank(message = "Meter number cannot be blank")
    private String meterNumber;

    @NotBlank(message = "Location cannot be blank")
    private String location;

    @JsonAlias("customerName")
    @NotBlank(message = "Owner cannot be blank")
    private String owner;

    private String status; // Optional; defaults to ACTIVE

    @Positive(message = "Threshold must be greater than zero")
    private Double threshold; // Optional; defaults to 50.0

    private Long userId; // Optional: user ID of owner

    private LocalDate installedDate; // Optional; defaults to today

    public MeterRequest() {
    }

    public MeterRequest(String meterNumber, String location, String owner, String status) {
        this.meterNumber = meterNumber;
        this.location = location;
        this.owner = owner;
        this.status = status;
        this.threshold = 50.0;
    }

    public MeterRequest(String meterNumber, String location, String owner, String status, Double threshold) {
        this(meterNumber, location, owner, status, threshold, null);
    }

    public MeterRequest(String meterNumber, String location, String owner, String status, Double threshold, Long userId) {
        this.meterNumber = meterNumber;
        this.location = location;
        this.owner = owner;
        this.status = status;
        this.threshold = threshold;
        this.userId = userId;
    }

    public String getMeterNumber() {
        return meterNumber;
    }

    public void setMeterNumber(String meterNumber) {
        this.meterNumber = meterNumber;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getOwner() {
        return owner;
    }

    public void setOwner(String owner) {
        this.owner = owner;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Double getThreshold() {
        return threshold;
    }

    public void setThreshold(Double threshold) {
        this.threshold = threshold;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public LocalDate getInstalledDate() {
        return installedDate;
    }

    public void setInstalledDate(LocalDate installedDate) {
        this.installedDate = installedDate;
    }
}
