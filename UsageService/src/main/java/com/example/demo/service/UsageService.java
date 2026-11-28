package com.example.demo.service;

import com.example.demo.client.AlertClient;
import com.example.demo.client.MeterClient;
import com.example.demo.dto.*;
import com.example.demo.exception.ForbiddenException;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.exception.ServiceUnavailableException;
import com.example.demo.model.UsageRecord;
import com.example.demo.repository.UsageRepository;
import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class UsageService {

    private static final Logger log = LoggerFactory.getLogger(UsageService.class);

    private final UsageRepository usageRepository;
    private final MeterClient meterClient;
    private final AlertClient alertClient;

    public UsageService(UsageRepository usageRepository,
                        MeterClient meterClient,
                        AlertClient alertClient) {
        this.usageRepository = usageRepository;
        this.meterClient = meterClient;
        this.alertClient = alertClient;
    }

    @Transactional
    public MeterReadingDto recordUsage(UsageRequest request) {
        return recordUsage(request, null, null);
    }

    @Transactional
    public MeterReadingDto recordUsage(UsageRequest request, Long requesterUserId, String requesterRole) {
        // Validate meter exists and requester has access in a single Eureka-routed call
        MeterDto meter = verifyMeterAccess(request.getMeterId(), requesterUserId, requesterRole);

        LocalDateTime timestamp = (request.getTimestamp() != null) ? request.getTimestamp() : LocalDateTime.now();

        Double voltage = (request.getVoltage() != null && request.getVoltage() > 0)
                ? request.getVoltage()
                : 230.0;

        UsageRecord record = new UsageRecord(
                request.getMeterId(),
                timestamp,
                request.getConsumption(),
                voltage
        );

        UsageRecord saved = usageRepository.save(record);

        // Threshold breach check & automatic ALERT-SERVICE call
        double threshold = (meter.getThreshold() != null && meter.getThreshold() > 0)
                ? meter.getThreshold()
                : 50.0;

        if (request.getConsumption() > threshold) {
            try {
                String alertMsg = String.format(
                        "Critical Overload: Meter %s (ID: %d) exceeded safety threshold of %.2f kWh with consumption of %.2f kWh!",
                        meter.getMeterNumber(), request.getMeterId(), threshold, request.getConsumption());

                AlertRequestDto alertReq = new AlertRequestDto(
                        request.getMeterId(),
                        threshold,
                        request.getConsumption(),
                        alertMsg,
                        "OPEN"
                );
                alertReq.setUsageId(saved.getId());
                alertReq.setType("OVERLOAD");
                alertReq.setSeverity("HIGH");

                alertClient.createAlert(alertReq);
                log.info("Dispatched anomaly alert to ALERT-SERVICE for meter {}", request.getMeterId());
            } catch (Exception e) {
                log.error("Failed to post alert to ALERT-SERVICE: {}", e.getMessage());
            }
        }

        return toDto(saved);
    }

    @Transactional(readOnly = true)
    public List<MeterReadingDto> getReadingsForMeter(Long meterId, LocalDateTime from, LocalDateTime to) {
        return getReadingsForMeter(meterId, from, to, null, null);
    }

    @Transactional(readOnly = true)
    public List<MeterReadingDto> getReadingsForMeter(Long meterId, LocalDateTime from, LocalDateTime to,
                                                     Long requesterUserId, String requesterRole) {
        verifyMeterAccess(meterId, requesterUserId, requesterRole);

        List<UsageRecord> records = (from != null && to != null)
                ? usageRepository.findByMeterIdAndTimestampBetweenOrderByTimestampDesc(meterId, from, to)
                : usageRepository.findByMeterIdOrderByTimestampDesc(meterId);

        if (!records.isEmpty()) {
            return records.stream().map(this::toDto).collect(Collectors.toList());
        }
        return fetchFallbackMeterReadings(meterId, from, to);
    }

    @Transactional(readOnly = true)
    public List<MeterReadingDto> getAllReadings() {
        return getAllReadings(null, null);
    }

    @Transactional(readOnly = true)
    public List<MeterReadingDto> getAllReadings(Long requesterUserId, String requesterRole) {
        if ("USER".equalsIgnoreCase(requesterRole) && requesterUserId != null) {
            try {
                List<MeterDto> userMeters = meterClient.getMetersByUserId(requesterUserId);
                if (userMeters == null || userMeters.isEmpty()) {
                    return Collections.emptyList();
                }
                List<Long> meterIds = userMeters.stream().map(MeterDto::getMeterId).collect(Collectors.toList());
                return usageRepository.findByMeterIdInOrderByTimestampDesc(meterIds).stream()
                        .map(this::toDto)
                        .collect(Collectors.toList());
            } catch (Exception e) {
                log.warn("Could not fetch user meters for getAllReadings: {}", e.getMessage());
                return Collections.emptyList();
            }
        }
        return usageRepository.findAllByOrderByTimestampDesc().stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public UsageResponse getDailyUsage(Long meterId) {
        return getDailyUsage(meterId, null, null);
    }

    @Transactional(readOnly = true)
    public UsageResponse getDailyUsage(Long meterId, Long requesterUserId, String requesterRole) {
        LocalDateTime end = LocalDateTime.now();
        return getUsageReport(meterId, "DAILY (Last 24 Hours)", end.minusHours(24), end, requesterUserId, requesterRole);
    }

    @Transactional(readOnly = true)
    public UsageResponse getWeeklyUsage(Long meterId) {
        return getWeeklyUsage(meterId, null, null);
    }

    @Transactional(readOnly = true)
    public UsageResponse getWeeklyUsage(Long meterId, Long requesterUserId, String requesterRole) {
        LocalDateTime end = LocalDateTime.now();
        return getUsageReport(meterId, "WEEKLY (Last 7 Days)", end.minusDays(7), end, requesterUserId, requesterRole);
    }

    @Transactional(readOnly = true)
    public UsageResponse getMonthlyUsage(Long meterId) {
        return getMonthlyUsage(meterId, null, null);
    }

    @Transactional(readOnly = true)
    public UsageResponse getMonthlyUsage(Long meterId, Long requesterUserId, String requesterRole) {
        LocalDateTime end = LocalDateTime.now();
        return getUsageReport(meterId, "MONTHLY (Last 30 Days)", end.minusDays(30), end, requesterUserId, requesterRole);
    }

    @Transactional(readOnly = true)
    public UsageResponse getSummary(Long meterId) {
        return getSummary(meterId, null, null);
    }

    @Transactional(readOnly = true)
    public UsageResponse getSummary(Long meterId, Long requesterUserId, String requesterRole) {
        return getUsageReport(meterId, "SUMMARY (All-Time)", null, null, requesterUserId, requesterRole);
    }

    @Transactional(readOnly = true)
    public UsageResponse getUsageReport(Long meterId, String period, LocalDateTime from, LocalDateTime to,
                                        Long requesterUserId, String requesterRole) {
        verifyMeterAccess(meterId, requesterUserId, requesterRole);

        List<UsageRecord> records = (from != null && to != null)
                ? usageRepository.findByMeterIdAndTimestampBetweenOrderByTimestampDesc(meterId, from, to)
                : usageRepository.findByMeterIdOrderByTimestampDesc(meterId);

        if (!records.isEmpty()) {
            List<MeterReadingDto> dtos = records.stream().map(this::toDto).collect(Collectors.toList());
            if (from != null && to != null) {
                double total = round2(safeDouble(usageRepository.sumConsumptionByMeterIdAndTimestampBetween(meterId, from, to)));
                double avg = round2(safeDouble(usageRepository.avgConsumptionByMeterIdAndTimestampBetween(meterId, from, to)));
                double max = round2(safeDouble(usageRepository.maxConsumptionByMeterIdAndTimestampBetween(meterId, from, to)));
                double min = round2(safeDouble(usageRepository.minConsumptionByMeterIdAndTimestampBetween(meterId, from, to)));
                return new UsageResponse(meterId, period, dtos.size(), total, avg, max, min, dtos);
            }
            return buildUsageResponse(meterId, period, dtos);
        }

        List<MeterReadingDto> fallback = fetchFallbackMeterReadings(meterId, from, to);
        return buildUsageResponse(meterId, period, fallback);
    }

    @Transactional(readOnly = true)
    public DashboardSummaryDto getDashboardSummary() {
        return getDashboardSummary(null, null);
    }

    @Transactional(readOnly = true)
    public DashboardSummaryDto getDashboardSummary(Long requesterUserId, String requesterRole) {
        List<MeterDto> meters = new ArrayList<>();
        try {
            if ("USER".equalsIgnoreCase(requesterRole) && requesterUserId != null) {
                meters = meterClient.getMetersByUserId(requesterUserId);
            } else {
                meters = meterClient.getAllMeters();
            }
        } catch (Exception e) {
            log.warn("Could not fetch meters for dashboard: {}", e.getMessage());
        }

        int totalMeters = meters.size();
        int activeMeters = (int) meters.stream().filter(m -> "ACTIVE".equalsIgnoreCase(m.getStatus())).count();
        int inactiveMeters = totalMeters - activeMeters;

        List<Long> meterIds = meters.stream().map(MeterDto::getMeterId).collect(Collectors.toList());

        List<UsageRecord> allReadings;
        if ("USER".equalsIgnoreCase(requesterRole) && requesterUserId != null) {
            allReadings = meterIds.isEmpty() ? List.of() : usageRepository.findByMeterIdInOrderByTimestampDesc(meterIds);
        } else {
            allReadings = usageRepository.findAllByOrderByTimestampDesc();
        }

        int totalReadings = allReadings.size();

        LocalDateTime startOfToday = LocalDate.now().atStartOfDay();
        double todayConsumption = round2(allReadings.stream()
                .filter(r -> r.getTimestamp() != null && r.getTimestamp().isAfter(startOfToday))
                .mapToDouble(UsageRecord::getConsumption)
                .sum());

        double totalConsumption = round2(allReadings.stream()
                .mapToDouble(UsageRecord::getConsumption)
                .sum());

        List<AlertResponseDto> openAlerts = new ArrayList<>();
        try {
            openAlerts = alertClient.getAlertsByStatus("OPEN");
        } catch (Exception e) {
            log.warn("Could not fetch open alerts for dashboard: {}", e.getMessage());
        }

        List<AlertResponseDto> allAlerts = new ArrayList<>();
        try {
            allAlerts = alertClient.getAllAlerts();
        } catch (Exception e) {
            log.warn("Could not fetch all alerts for dashboard: {}", e.getMessage());
        }

        if ("USER".equalsIgnoreCase(requesterRole) && requesterUserId != null) {
            Set<Long> userMeterSet = new HashSet<>(meterIds);
            openAlerts = openAlerts.stream().filter(a -> userMeterSet.contains(a.getMeterId())).collect(Collectors.toList());
            allAlerts = allAlerts.stream().filter(a -> userMeterSet.contains(a.getMeterId())).collect(Collectors.toList());
        }

        List<MeterReadingDto> recentReadings = allReadings.stream()
                .limit(10)
                .map(this::toDto)
                .collect(Collectors.toList());

        List<AlertResponseDto> recentAlerts = allAlerts.stream()
                .limit(10)
                .collect(Collectors.toList());

        return new DashboardSummaryDto(
                totalMeters,
                activeMeters,
                inactiveMeters,
                totalReadings,
                todayConsumption,
                totalConsumption,
                openAlerts.size(),
                recentAlerts,
                recentReadings
        );
    }

    private MeterDto verifyMeterAccess(Long meterId, Long requesterUserId, String requesterRole) {
        MeterDto meter;
        try {
            meter = meterClient.getMeterById(meterId);
            if (meter == null) {
                throw new ResourceNotFoundException("Meter not found with id: " + meterId);
            }
        } catch (FeignException.NotFound e) {
            throw new ResourceNotFoundException("Meter not found with id: " + meterId);
        } catch (FeignException.Forbidden e) {
            throw new ForbiddenException("Access denied: You do not have permission to access meter #" + meterId);
        } catch (FeignException e) {
            log.error("METER-SERVICE communication failed for meter {}: {}", meterId, e.getMessage());
            throw new ServiceUnavailableException("METER-SERVICE is currently unavailable. Could not verify meter #" + meterId);
        }

        if ("USER".equalsIgnoreCase(requesterRole) && requesterUserId != null) {
            if (meter.getUserId() == null || !meter.getUserId().equals(requesterUserId)) {
                throw new ForbiddenException("Access denied: You do not have permission to view readings for meter #" + meterId);
            }
        }
        return meter;
    }

    private List<MeterReadingDto> fetchFallbackMeterReadings(Long meterId, LocalDateTime from, LocalDateTime to) {
        try {
            List<MeterReadingDto> remote = meterClient.getReadingsForMeter(meterId);
            if (remote == null || remote.isEmpty()) {
                return Collections.emptyList();
            }
            if (from != null && to != null) {
                return remote.stream()
                        .filter(r -> r.getTimestamp() != null && !r.getTimestamp().isBefore(from) && !r.getTimestamp().isAfter(to))
                        .collect(Collectors.toList());
            }
            return remote;
        } catch (Exception e) {
            log.warn("Fallback reading lookup failed for meter {}: {}", meterId, e.getMessage());
            return Collections.emptyList();
        }
    }

    private MeterReadingDto toDto(UsageRecord record) {
        return new MeterReadingDto(
                record.getId(),
                record.getMeterId(),
                record.getTimestamp(),
                record.getConsumption(),
                record.getVoltage()
        );
    }

    private UsageResponse buildUsageResponse(Long meterId, String period, List<MeterReadingDto> readings) {
        if (readings == null || readings.isEmpty()) {
            return new UsageResponse(meterId, period, 0, 0.0, 0.0, 0.0, 0.0, Collections.emptyList());
        }

        double total = readings.stream()
                .mapToDouble(r -> (r.getConsumption() != null) ? r.getConsumption() : 0.0)
                .sum();
        double avg = total / readings.size();
        double max = readings.stream()
                .mapToDouble(r -> (r.getConsumption() != null) ? r.getConsumption() : 0.0)
                .max().orElse(0.0);
        double min = readings.stream()
                .mapToDouble(r -> (r.getConsumption() != null) ? r.getConsumption() : 0.0)
                .min().orElse(0.0);

        return new UsageResponse(
                meterId,
                period,
                readings.size(),
                round2(total),
                round2(avg),
                round2(max),
                round2(min),
                readings
        );
    }

    private double safeDouble(Double value) {
        return value != null ? value : 0.0;
    }

    private double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
