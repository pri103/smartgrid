package com.example.demo.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDate;

public class MeterDto {

    @JsonAlias("id")
    private Long meterId;

    @JsonAlias("meterCode")
    private String meterNumber;

    private String location;

    @JsonAlias("customerName")
    private String owner;

    private String status;
    private Double threshold;
    private Long userId;
    private LocalDate installedDate;

    public MeterDto() {
    }

    public MeterDto(Long meterId, String meterNumber, String location, String owner, String status, Double threshold) {
        this(meterId, meterNumber, location, owner, status, threshold, null, null);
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

    public Long getMeterId() {
        return meterId;
    }

    public void setMeterId(Long meterId) {
        this.meterId = meterId;
    }

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    public Long getId() {
        return meterId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getMeterNumber() {
        return meterNumber;
    }

    public void setMeterNumber(String meterNumber) {
        this.meterNumber = meterNumber;
    }

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    public String getMeterCode() {
        return meterNumber;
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

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    public String getCustomerName() {
        return owner;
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

    public LocalDate getInstalledDate() {
        return installedDate;
    }

    public void setInstalledDate(LocalDate installedDate) {
        this.installedDate = installedDate;
    }
}
