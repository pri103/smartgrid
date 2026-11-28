package com.example.demo.service;

import com.example.demo.dto.ForecastResponseDto;
import com.example.demo.dto.ForecastResponseDto.DailyForecastPoint;
import com.example.demo.dto.MeterDto;
import com.example.demo.model.UsageRecord;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Explainable next-day consumption forecaster using recent Weighted Moving Average + damped Linear Trend.
 */
public class ConsumptionForecastEngine {

    private static final int DAILY_LOOKBACK_DAYS = 7;

    public ForecastResponseDto forecastNextDay(Long meterId, MeterDto meter, List<UsageRecord> records) {
        ForecastResponseDto response = new ForecastResponseDto();
        response.setMeterId(meterId);
        response.setMeterNumber(meter != null ? meter.getMeterNumber() : ("M-" + meterId));
        response.setForecastDate(LocalDate.now().plusDays(1));

        if (records == null || records.isEmpty()) {
            response.setPredictedConsumption(0.0);
            response.setConfidenceLow(0.0);
            response.setConfidenceHigh(0.0);
            response.setRecentDailyAverage(0.0);
            response.setHistoricalAveragePerReading(0.0);
            response.setStandardDeviation(0.0);
            response.setTrendSlope(0.0);
            response.setDataPointsUsed(0);
            response.setSufficientData(false);
            response.setMethod("NO_HISTORY");
            response.setExplanation("No historical usage records found for this meter yet.");
            response.setHistoricalDailyTotals(List.of());
            return response;
        }

        double totalAll = records.stream()
                .mapToDouble(r -> r.getConsumption() != null ? r.getConsumption() : 0.0)
                .sum();
        double avgPerReading = round2(totalAll / records.size());
        response.setHistoricalAveragePerReading(avgPerReading);

        Map<LocalDate, List<UsageRecord>> byDay = new TreeMap<>();
        for (UsageRecord r : records) {
            if (r.getTimestamp() != null) {
                byDay.computeIfAbsent(r.getTimestamp().toLocalDate(), k -> new ArrayList<>()).add(r);
            }
        }

        List<DailyForecastPoint> dailyPoints = new ArrayList<>();
        for (Map.Entry<LocalDate, List<UsageRecord>> entry : byDay.entrySet()) {
            double dayTotal = entry.getValue().stream()
                    .mapToDouble(r -> r.getConsumption() != null ? r.getConsumption() : 0.0)
                    .sum();
            dailyPoints.add(new DailyForecastPoint(entry.getKey(), round2(dayTotal), entry.getValue().size()));
        }
        dailyPoints.sort(Comparator.comparing(DailyForecastPoint::getDate));
        response.setHistoricalDailyTotals(dailyPoints);

        int windowStart = Math.max(0, dailyPoints.size() - DAILY_LOOKBACK_DAYS);
        List<DailyForecastPoint> recentDays = dailyPoints.subList(windowStart, dailyPoints.size());
        int n = recentDays.size();
        response.setDataPointsUsed(n);

        double simpleDailyAvg = recentDays.stream().mapToDouble(DailyForecastPoint::getTotalConsumption).average().orElse(0.0);
        response.setRecentDailyAverage(round2(simpleDailyAvg));

        double dailyStdDev = computeSampleStdDev(recentDays.stream().map(DailyForecastPoint::getTotalConsumption).toList(), simpleDailyAvg);
        response.setStandardDeviation(round2(dailyStdDev));

        if (n < 3) {
            double predicted = round2(simpleDailyAvg);
            response.setPredictedConsumption(predicted);
            response.setConfidenceLow(round2(Math.max(0.0, predicted - dailyStdDev)));
            response.setConfidenceHigh(round2(predicted + dailyStdDev));
            response.setTrendSlope(0.0);
            response.setSufficientData(false);
            response.setMethod("SIMPLE_DAILY_AVERAGE_LIMITED_HISTORY");
            response.setExplanation(String.format(
                    "Only %d day(s) of historical telemetry available (minimum 3 days recommended). Forecast uses simple daily average of %.2f kWh.",
                    n, predicted));
            return response;
        }

        // Linearly weighted moving average (weights 1..n favor most recent days)
        double weightedSum = 0.0;
        double weightTotal = 0.0;
        for (int i = 0; i < n; i++) {
            double weight = i + 1.0;
            weightedSum += recentDays.get(i).getTotalConsumption() * weight;
            weightTotal += weight;
        }
        double wma = weightedSum / weightTotal;

        // Ordinary least-squares daily slope, damped to +/- 25% of WMA to avoid wild outlier swings
        double rawSlope = computeLinearSlope(recentDays);
        double maxStep = Math.max(wma * 0.25, 1.0);
        double dampedSlope = Math.max(-maxStep, Math.min(maxStep, rawSlope));

        double predicted = round2(Math.max(0.0, wma + dampedSlope));
        double margin = Math.max(dailyStdDev, predicted * 0.05);

        response.setPredictedConsumption(predicted);
        response.setConfidenceLow(round2(Math.max(0.0, predicted - margin)));
        response.setConfidenceHigh(round2(predicted + margin));
        response.setTrendSlope(round2(dampedSlope));
        response.setSufficientData(true);
        response.setMethod("WEIGHTED_MOVING_AVERAGE_WITH_LINEAR_TREND");
        response.setExplanation(String.format(
                "Computed from last %d active day(s): weighted moving average %.2f kWh/day with damped daily trend %+.2f kWh/day -> %.2f kWh predicted (+/- %.2f kWh).",
                n, round2(wma), round2(dampedSlope), predicted, round2(margin)));
        return response;
    }

    private double computeLinearSlope(List<DailyForecastPoint> points) {
        int n = points.size();
        if (n < 2) return 0.0;
        double sumX = 0.0, sumY = 0.0, sumXY = 0.0, sumXX = 0.0;
        for (int i = 0; i < n; i++) {
            double x = i;
            double y = points.get(i).getTotalConsumption();
            sumX += x;
            sumY += y;
            sumXY += x * y;
            sumXX += x * x;
        }
        double denom = (n * sumXX) - (sumX * sumX);
        if (Math.abs(denom) < 1e-9) return 0.0;
        return ((n * sumXY) - (sumX * sumY)) / denom;
    }

    private double computeSampleStdDev(List<Double> values, double mean) {
        if (values.size() < 2) return 0.0;
        double sq = 0.0;
        for (double v : values) {
            sq += Math.pow(v - mean, 2);
        }
        return Math.sqrt(sq / (values.size() - 1));
    }

    private double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
