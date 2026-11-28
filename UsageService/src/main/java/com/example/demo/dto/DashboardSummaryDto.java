package com.example.demo.dto;

import java.util.List;

public class DashboardSummaryDto {
    private int totalMeters;
    private int activeMeters;
    private int inactiveMeters;
    private int totalReadings;
    private double todayConsumption;
    private double totalConsumption;
    private int activeAlertsCount;
    private List<AlertResponseDto> recentAlerts;
    private List<MeterReadingDto> recentReadings;

    public DashboardSummaryDto() {
    }

    public DashboardSummaryDto(int totalMeters, int activeMeters, int inactiveMeters, int totalReadings,
                               double todayConsumption, double totalConsumption, int activeAlertsCount,
                               List<AlertResponseDto> recentAlerts, List<MeterReadingDto> recentReadings) {
        this.totalMeters = totalMeters;
        this.activeMeters = activeMeters;
        this.inactiveMeters = inactiveMeters;
        this.totalReadings = totalReadings;
        this.todayConsumption = todayConsumption;
        this.totalConsumption = totalConsumption;
        this.activeAlertsCount = activeAlertsCount;
        this.recentAlerts = recentAlerts;
        this.recentReadings = recentReadings;
    }

    public int getTotalMeters() {
        return totalMeters;
    }

    public void setTotalMeters(int totalMeters) {
        this.totalMeters = totalMeters;
    }

    public int getActiveMeters() {
        return activeMeters;
    }

    public void setActiveMeters(int activeMeters) {
        this.activeMeters = activeMeters;
    }

    public int getInactiveMeters() {
        return inactiveMeters;
    }

    public void setInactiveMeters(int inactiveMeters) {
        this.inactiveMeters = inactiveMeters;
    }

    public int getTotalReadings() {
        return totalReadings;
    }

    public void setTotalReadings(int totalReadings) {
        this.totalReadings = totalReadings;
    }

    public double getTodayConsumption() {
        return todayConsumption;
    }

    public void setTodayConsumption(double todayConsumption) {
        this.todayConsumption = todayConsumption;
    }

    public double getTotalConsumption() {
        return totalConsumption;
    }

    public void setTotalConsumption(double totalConsumption) {
        this.totalConsumption = totalConsumption;
    }

    public int getActiveAlertsCount() {
        return activeAlertsCount;
    }

    public void setActiveAlertsCount(int activeAlertsCount) {
        this.activeAlertsCount = activeAlertsCount;
    }

    public List<AlertResponseDto> getRecentAlerts() {
        return recentAlerts;
    }

    public void setRecentAlerts(List<AlertResponseDto> recentAlerts) {
        this.recentAlerts = recentAlerts;
    }

    public List<MeterReadingDto> getRecentReadings() {
        return recentReadings;
    }

    public void setRecentReadings(List<MeterReadingDto> recentReadings) {
        this.recentReadings = recentReadings;
    }
}
