package com.example.demo.dto;

import java.util.List;

public class UsageResponse {

    private Long meterId;
    private String period;
    private int totalReadings;
    private double totalConsumption;
    private double averageConsumption;
    private double maxConsumption;
    private double minConsumption;
    private List<MeterReadingDto> readings;

    public UsageResponse() {
    }

    public UsageResponse(Long meterId, String period, int totalReadings, double totalConsumption,
                         double averageConsumption, double maxConsumption, double minConsumption,
                         List<MeterReadingDto> readings) {
        this.meterId = meterId;
        this.period = period;
        this.totalReadings = totalReadings;
        this.totalConsumption = totalConsumption;
        this.averageConsumption = averageConsumption;
        this.maxConsumption = maxConsumption;
        this.minConsumption = minConsumption;
        this.readings = readings;
    }

    public Long getMeterId() {
        return meterId;
    }

    public void setMeterId(Long meterId) {
        this.meterId = meterId;
    }

    public String getPeriod() {
        return period;
    }

    public void setPeriod(String period) {
        this.period = period;
    }

    public int getTotalReadings() {
        return totalReadings;
    }

    public void setTotalReadings(int totalReadings) {
        this.totalReadings = totalReadings;
    }

    public double getTotalConsumption() {
        return totalConsumption;
    }

    public void setTotalConsumption(double totalConsumption) {
        this.totalConsumption = totalConsumption;
    }

    public double getAverageConsumption() {
        return averageConsumption;
    }

    public void setAverageConsumption(double averageConsumption) {
        this.averageConsumption = averageConsumption;
    }

    public double getMaxConsumption() {
        return maxConsumption;
    }

    public void setMaxConsumption(double maxConsumption) {
        this.maxConsumption = maxConsumption;
    }

    public double getMinConsumption() {
        return minConsumption;
    }

    public void setMinConsumption(double minConsumption) {
        this.minConsumption = minConsumption;
    }

    public List<MeterReadingDto> getReadings() {
        return readings;
    }

    public void setReadings(List<MeterReadingDto> readings) {
        this.readings = readings;
    }
}
