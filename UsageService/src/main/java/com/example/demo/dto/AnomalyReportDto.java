package com.example.demo.dto;

import java.util.List;

public class AnomalyReportDto {

    private Long meterId;
    private String meterNumber;
    private int totalReadingsAnalyzed;
    private int anomalyCount;
    private boolean sufficientHistoricalData;
    private double recentAverageConsumption;
    private double standardDeviation;
    private List<AnomalyDto> anomalies;

    public AnomalyReportDto() {
    }

    public AnomalyReportDto(Long meterId, String meterNumber, int totalReadingsAnalyzed, int anomalyCount,
                            boolean sufficientHistoricalData, double recentAverageConsumption,
                            double standardDeviation, List<AnomalyDto> anomalies) {
        this.meterId = meterId;
        this.meterNumber = meterNumber;
        this.totalReadingsAnalyzed = totalReadingsAnalyzed;
        this.anomalyCount = anomalyCount;
        this.sufficientHistoricalData = sufficientHistoricalData;
        this.recentAverageConsumption = recentAverageConsumption;
        this.standardDeviation = standardDeviation;
        this.anomalies = anomalies;
    }

    public Long getMeterId() { return meterId; }
    public void setMeterId(Long meterId) { this.meterId = meterId; }
    public String getMeterNumber() { return meterNumber; }
    public void setMeterNumber(String meterNumber) { this.meterNumber = meterNumber; }
    public int getTotalReadingsAnalyzed() { return totalReadingsAnalyzed; }
    public void setTotalReadingsAnalyzed(int totalReadingsAnalyzed) { this.totalReadingsAnalyzed = totalReadingsAnalyzed; }
    public int getAnomalyCount() { return anomalyCount; }
    public void setAnomalyCount(int anomalyCount) { this.anomalyCount = anomalyCount; }
    public boolean isSufficientHistoricalData() { return sufficientHistoricalData; }
    public void setSufficientHistoricalData(boolean sufficientHistoricalData) { this.sufficientHistoricalData = sufficientHistoricalData; }
    public double getRecentAverageConsumption() { return recentAverageConsumption; }
    public void setRecentAverageConsumption(double recentAverageConsumption) { this.recentAverageConsumption = recentAverageConsumption; }
    public double getStandardDeviation() { return standardDeviation; }
    public void setStandardDeviation(double standardDeviation) { this.standardDeviation = standardDeviation; }
    public List<AnomalyDto> getAnomalies() { return anomalies; }
    public void setAnomalies(List<AnomalyDto> anomalies) { this.anomalies = anomalies; }
}
