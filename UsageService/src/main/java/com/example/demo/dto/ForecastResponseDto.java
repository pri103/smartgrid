package com.example.demo.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDate;
import java.util.List;

public class ForecastResponseDto {

    private Long meterId;
    private String meterNumber;
    private LocalDate forecastDate;
    private double predictedConsumption;
    private double confidenceLow;
    private double confidenceHigh;
    private double recentDailyAverage;
    private double historicalAveragePerReading;
    private double standardDeviation;
    private double trendSlope;
    private int dataPointsUsed;
    private boolean sufficientData;
    private String method;
    private String explanation;
    private List<DailyForecastPoint> historicalDailyTotals;

    public ForecastResponseDto() {
    }

    public static class DailyForecastPoint {
        private LocalDate date;
        private double totalConsumption;
        private int readingsCount;

        public DailyForecastPoint() {
        }

        public DailyForecastPoint(LocalDate date, double totalConsumption, int readingsCount) {
            this.date = date;
            this.totalConsumption = totalConsumption;
            this.readingsCount = readingsCount;
        }

        public LocalDate getDate() { return date; }
        public void setDate(LocalDate date) { this.date = date; }
        public double getTotalConsumption() { return totalConsumption; }
        public void setTotalConsumption(double totalConsumption) { this.totalConsumption = totalConsumption; }
        public int getReadingsCount() { return readingsCount; }
        public void setReadingsCount(int readingsCount) { this.readingsCount = readingsCount; }
    }

    public Long getMeterId() { return meterId; }
    public void setMeterId(Long meterId) { this.meterId = meterId; }
    public String getMeterNumber() { return meterNumber; }
    public void setMeterNumber(String meterNumber) { this.meterNumber = meterNumber; }
    public LocalDate getForecastDate() { return forecastDate; }
    public void setForecastDate(LocalDate forecastDate) { this.forecastDate = forecastDate; }
    public double getPredictedConsumption() { return predictedConsumption; }
    public void setPredictedConsumption(double predictedConsumption) { this.predictedConsumption = predictedConsumption; }

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    public double getPredictedKwh() { return predictedConsumption; }

    public double getConfidenceLow() { return confidenceLow; }
    public void setConfidenceLow(double confidenceLow) { this.confidenceLow = confidenceLow; }
    public double getConfidenceHigh() { return confidenceHigh; }
    public void setConfidenceHigh(double confidenceHigh) { this.confidenceHigh = confidenceHigh; }
    public double getRecentDailyAverage() { return recentDailyAverage; }
    public void setRecentDailyAverage(double recentDailyAverage) { this.recentDailyAverage = recentDailyAverage; }
    public double getHistoricalAveragePerReading() { return historicalAveragePerReading; }
    public void setHistoricalAveragePerReading(double historicalAveragePerReading) { this.historicalAveragePerReading = historicalAveragePerReading; }
    public double getStandardDeviation() { return standardDeviation; }
    public void setStandardDeviation(double standardDeviation) { this.standardDeviation = standardDeviation; }
    public double getTrendSlope() { return trendSlope; }
    public void setTrendSlope(double trendSlope) { this.trendSlope = trendSlope; }
    public int getDataPointsUsed() { return dataPointsUsed; }
    public void setDataPointsUsed(int dataPointsUsed) { this.dataPointsUsed = dataPointsUsed; }
    public boolean isSufficientData() { return sufficientData; }
    public void setSufficientData(boolean sufficientData) { this.sufficientData = sufficientData; }
    public String getMethod() { return method; }
    public void setMethod(String method) { this.method = method; }
    public String getExplanation() { return explanation; }
    public void setExplanation(String explanation) { this.explanation = explanation; }
    public List<DailyForecastPoint> getHistoricalDailyTotals() { return historicalDailyTotals; }
    public void setHistoricalDailyTotals(List<DailyForecastPoint> historicalDailyTotals) { this.historicalDailyTotals = historicalDailyTotals; }
}
