package com.example.demo.service;

import com.example.demo.dto.AnomalyDto;
import com.example.demo.dto.MeterDto;
import com.example.demo.model.UsageRecord;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Pure rule-based + statistical (Z-score) anomaly detection engine for smart meter readings.
 */
public class AnomalyDetectionEngine {

    public static final int MIN_HISTORY_FOR_STATS = 5;
    public static final int STATS_WINDOW = 30;
    public static final double Z_SCORE_SPIKE_THRESHOLD = 2.5;
    public static final double MIN_LOW_VOLTAGE = 200.0;
    public static final double TAMPER_LOW_VOLTAGE_CUTOFF = 50.0;
    public static final double MIN_SPIKE_DELTA_KWH = 5.0;

    public record StatsSummary(boolean sufficientData, double mean, double stdDev) {
    }

    public List<AnomalyDto> evaluate(UsageRecord current, MeterDto meter, List<UsageRecord> historicalRecords) {
        List<UsageRecord> history = (historicalRecords == null) ? List.of() : historicalRecords.stream()
                .filter(r -> current.getId() == null || !current.getId().equals(r.getId()))
                .sorted(Comparator.comparing(UsageRecord::getTimestamp))
                .toList();

        StatsSummary stats = computeStats(history);
        double threshold = (meter != null && meter.getThreshold() != null && meter.getThreshold() > 0)
                ? meter.getThreshold()
                : 50.0;
        String meterLabel = (meter != null && meter.getMeterNumber() != null && !meter.getMeterNumber().isBlank())
                ? meter.getMeterNumber()
                : ("M-" + current.getMeterId());

        double consumption = (current.getConsumption() != null) ? current.getConsumption() : 0.0;
        double voltage = (current.getVoltage() != null) ? current.getVoltage() : 230.0;
        Double zScore = stats.sufficientData() ? computeZScore(consumption, stats.mean(), stats.stdDev()) : null;

        List<AnomalyDto> detected = new ArrayList<>();
        Set<String> seenTypes = new LinkedHashSet<>();

        // 1. Rule-based: OVERLOAD
        if (consumption > threshold && seenTypes.add("OVERLOAD")) {
            String severity = (consumption >= threshold * 1.5) ? "CRITICAL" : "HIGH";
            String msg = String.format(
                    "Critical Overload: Meter %s (ID: %d) exceeded safety threshold of %.2f kWh with consumption of %.2f kWh!",
                    meterLabel, current.getMeterId(), threshold, consumption);
            detected.add(buildAnomaly(current, meterLabel, "OVERLOAD", severity, threshold, stats, zScore, msg));
        }

        // 2. Rule-based: TAMPER (active load with dead voltage line OR sudden drop to zero from steady baseline)
        boolean deadVoltageWithLoad = voltage < TAMPER_LOW_VOLTAGE_CUTOFF && consumption > 1.0;
        boolean suddenDropToZero = history.size() >= 3
                && stats.mean() >= 10.0
                && consumption <= 0.5
                && voltage >= MIN_LOW_VOLTAGE;
        if ((deadVoltageWithLoad || suddenDropToZero) && seenTypes.add("TAMPER")) {
            String severity = deadVoltageWithLoad ? "CRITICAL" : "HIGH";
            String reason = deadVoltageWithLoad
                    ? String.format("reported %.2f kWh while line voltage dropped to %.1fV (possible meter bypass)", consumption, voltage)
                    : String.format("consumption dropped abruptly to %.2f kWh against historical baseline %.2f kWh at %.1fV", consumption, stats.mean(), voltage);
            String msg = String.format("Tamper Alert: Meter %s (ID: %d) %s", meterLabel, current.getMeterId(), reason);
            detected.add(buildAnomaly(current, meterLabel, "TAMPER", severity, threshold, stats, zScore, msg));
        }

        // 3. Rule-based: LOW_VOLTAGE (brownout / under-voltage while grid line is active)
        if (voltage >= TAMPER_LOW_VOLTAGE_CUTOFF && voltage < MIN_LOW_VOLTAGE && seenTypes.add("LOW_VOLTAGE")) {
            String severity = (voltage < 170.0) ? "CRITICAL" : (voltage < 185.0 ? "HIGH" : "MEDIUM");
            String msg = String.format(
                    "Low Voltage Anomaly: Meter %s (ID: %d) recorded %.1fV (safe minimum: %.1fV) at %.2f kWh",
                    meterLabel, current.getMeterId(), voltage, MIN_LOW_VOLTAGE, consumption);
            detected.add(buildAnomaly(current, meterLabel, "LOW_VOLTAGE", severity, threshold, stats, zScore, msg));
        }

        // 4. Statistical: SPIKE (Z-score outlier when sufficient historical data exists, guarded against low-variance false positives)
        if (stats.sufficientData() && zScore != null
                && zScore >= Z_SCORE_SPIKE_THRESHOLD
                && (consumption - stats.mean()) >= MIN_SPIKE_DELTA_KWH
                && consumption >= stats.mean() * 1.25
                && seenTypes.add("SPIKE")) {
            String severity = (zScore >= 4.0) ? "CRITICAL" : (zScore >= 3.0 ? "HIGH" : "MEDIUM");
            String msg = String.format(
                    "Statistical Spike: Meter %s (ID: %d) consumption %.2f kWh is %.2f std devs above recent mean %.2f kWh (sigma=%.2f)",
                    meterLabel, current.getMeterId(), consumption, zScore, stats.mean(), stats.stdDev());
            detected.add(buildAnomaly(current, meterLabel, "SPIKE", severity, threshold, stats, zScore, msg));
        }

        return detected;
    }

    public StatsSummary computeStats(List<UsageRecord> sortedHistory) {
        if (sortedHistory == null || sortedHistory.isEmpty()) {
            return new StatsSummary(false, 0.0, 0.0);
        }
        int start = Math.max(0, sortedHistory.size() - STATS_WINDOW);
        List<UsageRecord> window = sortedHistory.subList(start, sortedHistory.size());
        int n = window.size();
        double sum = 0.0;
        for (UsageRecord r : window) {
            sum += (r.getConsumption() != null) ? r.getConsumption() : 0.0;
        }
        double mean = sum / n;
        if (n < 2) {
            return new StatsSummary(false, round2(mean), 0.0);
        }
        double sqDiffSum = 0.0;
        for (UsageRecord r : window) {
            double val = (r.getConsumption() != null) ? r.getConsumption() : 0.0;
            sqDiffSum += Math.pow(val - mean, 2);
        }
        double stdDev = Math.sqrt(sqDiffSum / (n - 1));
        return new StatsSummary(n >= MIN_HISTORY_FOR_STATS, round2(mean), round2(stdDev));
    }

    public double computeZScore(double consumption, double mean, double stdDev) {
        // Floor standard deviation at 10% of mean (or 1.0 kWh) so steady flat histories don't trigger infinite z-scores on tiny fluctuations
        double effectiveStdDev = Math.max(stdDev, Math.max(mean * 0.10, 1.0));
        return round2((consumption - mean) / effectiveStdDev);
    }

    private AnomalyDto buildAnomaly(UsageRecord current, String meterLabel, String type, String severity,
                                    double threshold, StatsSummary stats, Double zScore, String message) {
        return new AnomalyDto(
                current.getId(),
                current.getMeterId(),
                meterLabel,
                type,
                severity,
                round2(current.getConsumption() != null ? current.getConsumption() : 0.0),
                round2(current.getVoltage() != null ? current.getVoltage() : 230.0),
                round2(threshold),
                stats.mean(),
                stats.stdDev(),
                zScore,
                message,
                current.getTimestamp()
        );
    }

    private double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
