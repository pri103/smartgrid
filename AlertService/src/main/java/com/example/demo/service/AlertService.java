package com.example.demo.service;

import com.example.demo.client.MeterClient;
import com.example.demo.dto.AlertRequest;
import com.example.demo.dto.AlertResponse;
import com.example.demo.dto.MeterDto;
import com.example.demo.dto.ThresholdConfigDto;
import com.example.demo.dto.ThresholdConfigRequest;
import com.example.demo.exception.ForbiddenException;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.model.Alert;
import com.example.demo.model.ThresholdConfig;
import com.example.demo.repository.AlertRepository;
import com.example.demo.repository.ThresholdConfigRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AlertService {

    private static final Set<String> ALERT_TYPES = Set.of("OVERLOAD", "SPIKE", "LOW_VOLTAGE", "TAMPER");
    private static final Set<String> SEVERITIES = Set.of("LOW", "MEDIUM", "HIGH", "CRITICAL");

    private final AlertRepository alertRepository;
    private final ThresholdConfigRepository thresholdConfigRepository;
    private final MeterClient meterClient;

    public AlertService(AlertRepository alertRepository,
                        ThresholdConfigRepository thresholdConfigRepository,
                        MeterClient meterClient) {
        this.alertRepository = alertRepository;
        this.thresholdConfigRepository = thresholdConfigRepository;
        this.meterClient = meterClient;
    }

    @Transactional
    public AlertResponse createAlert(AlertRequest request) {
        String normalizedType = normalizeToken(request.getType(), ALERT_TYPES, "OVERLOAD",
                "Alert type must be one of OVERLOAD, SPIKE, LOW_VOLTAGE, TAMPER");
        String normalizedSeverity = normalizeToken(request.getSeverity(), SEVERITIES, "HIGH",
                "Alert severity must be one of LOW, MEDIUM, HIGH, CRITICAL");

        // Prevent duplicate alerts for the same reading (usageId) and anomaly type
        if (request.getUsageId() != null) {
            Optional<Alert> existing = alertRepository.findFirstByUsageIdAndTypeOrderByCreatedAtDesc(
                    request.getUsageId(), normalizedType);
            if (existing.isPresent()) {
                return toAlertResponse(existing.get());
            }
        }

        String message = request.getMessage();
        if (message == null || message.isBlank()) {
            message = String.format("Anomaly detected (%s): consumption %.2f kWh (threshold %.2f kWh) for meter ID %d",
                    normalizedType, request.getActualConsumption(), request.getThreshold(), request.getMeterId());
        }

        Alert alert = new Alert(
                request.getMeterId(),
                request.getThreshold(),
                request.getActualConsumption(),
                message,
                request.getStatus()
        );
        alert.setUsageId(request.getUsageId());
        alert.setType(normalizedType);
        alert.setSeverity(normalizedSeverity);
        return toAlertResponse(alertRepository.save(alert));
    }

    @Transactional(readOnly = true)
    public List<AlertResponse> getAllAlerts() {
        return alertRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toAlertResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<AlertResponse> getAllAlerts(Long requesterUserId, String requesterRole) {
        if ("USER".equalsIgnoreCase(requesterRole) && requesterUserId != null) {
            try {
                List<MeterDto> userMeters = meterClient.getMetersByUserId(requesterUserId);
                if (userMeters == null || userMeters.isEmpty()) {
                    return List.of();
                }
                List<Long> meterIds = userMeters.stream()
                        .map(MeterDto::getMeterId)
                        .collect(Collectors.toList());
                return alertRepository.findByMeterIdInOrderByCreatedAtDesc(meterIds).stream()
                        .map(this::toAlertResponse)
                        .collect(Collectors.toList());
            } catch (Exception e) {
                return List.of();
            }
        }
        return getAllAlerts();
    }

    @Transactional(readOnly = true)
    public AlertResponse getAlertById(Long id) {
        return toAlertResponse(findAlertOrThrow(id));
    }

    @Transactional(readOnly = true)
    public AlertResponse getAlertById(Long id, Long requesterUserId, String requesterRole) {
        Alert alert = findAlertOrThrow(id);
        verifyMeterOwnershipIfUser(alert.getMeterId(), requesterUserId, requesterRole,
                "Access denied: You do not have permission to view alert #" + id);
        return toAlertResponse(alert);
    }

    @Transactional(readOnly = true)
    public List<AlertResponse> getAlertsByMeterId(Long meterId) {
        return getAlertsByMeterId(meterId, null, null);
    }

    @Transactional(readOnly = true)
    public List<AlertResponse> getAlertsByMeterId(Long meterId, Long requesterUserId, String requesterRole) {
        verifyMeterOwnershipIfUser(meterId, requesterUserId, requesterRole,
                "Access denied: You do not have permission to view alerts for meter #" + meterId);
        return alertRepository.findByMeterIdOrderByCreatedAtDesc(meterId).stream()
                .map(this::toAlertResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<AlertResponse> getAlertsByStatus(String status) {
        return alertRepository.findByStatusOrderByCreatedAtDesc(status.toUpperCase()).stream()
                .map(this::toAlertResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public AlertResponse acknowledgeAlert(Long id) {
        return acknowledgeAlert(id, null, null);
    }

    @Transactional
    public AlertResponse acknowledgeAlert(Long id, Long requesterUserId, String requesterRole) {
        Alert alert = findAlertOrThrow(id);
        verifyMeterOwnershipIfUser(alert.getMeterId(), requesterUserId, requesterRole,
                "Access denied: You do not have permission to acknowledge alert #" + id);
        alert.setStatus("ACKNOWLEDGED");
        return toAlertResponse(alertRepository.save(alert));
    }

    @Transactional
    public AlertResponse resolveAlert(Long id) {
        return resolveAlert(id, null, null);
    }

    @Transactional
    public AlertResponse resolveAlert(Long id, String resolutionNotes, String requesterRole) {
        if ("USER".equalsIgnoreCase(requesterRole)) {
            throw new ForbiddenException("Forbidden: ADMIN or FACILITY_MANAGER role required to resolve system alerts.");
        }
        Alert alert = findAlertOrThrow(id);
        alert.setStatus("RESOLVED");
        if (resolutionNotes != null && !resolutionNotes.isBlank()) {
            alert.setResolutionNotes(resolutionNotes);
        }
        alert.setResolvedAt(LocalDateTime.now());
        return toAlertResponse(alertRepository.save(alert));
    }

    @Transactional
    public void deleteAlert(Long id) {
        Alert alert = findAlertOrThrow(id);
        alertRepository.delete(alert);
    }

    @Transactional(readOnly = true)
    public List<ThresholdConfigDto> getAllThresholds() {
        return thresholdConfigRepository.findAll().stream()
                .map(this::toThresholdDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public ThresholdConfigDto getThresholdByMeterId(Long meterId) {
        return thresholdConfigRepository.findByMeterId(meterId)
                .map(this::toThresholdDto)
                .orElseGet(() -> {
                    MeterDto meter = meterClient.getMeterById(meterId);
                    if (meter == null) {
                        throw new ResourceNotFoundException("Threshold config not found for meter id: " + meterId);
                    }
                    double defaultLimit = (meter.getThreshold() != null && meter.getThreshold() > 0)
                            ? meter.getThreshold() : 50.0;
                    return new ThresholdConfigDto(null, meterId, defaultLimit, "SYSTEM_DEFAULT", null);
                });
    }

    @Transactional
    public ThresholdConfigDto upsertThreshold(Long meterId, ThresholdConfigRequest request, String updatedBy) {
        ThresholdConfig config = thresholdConfigRepository.findByMeterId(meterId)
                .orElseGet(() -> new ThresholdConfig(meterId, request.getMaxConsumptionKwh(), updatedBy));
        config.setMaxConsumptionKwh(request.getMaxConsumptionKwh());
        config.setUpdatedBy(updatedBy != null && !updatedBy.isBlank() ? updatedBy : "ADMIN");
        config.setUpdatedAt(LocalDateTime.now());
        return toThresholdDto(thresholdConfigRepository.save(config));
    }

    private String normalizeToken(String value, Set<String> allowed, String defaultValue, String errorMessage) {
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        String normalized = value.trim().toUpperCase();
        if (!allowed.contains(normalized)) {
            throw new IllegalArgumentException(errorMessage);
        }
        return normalized;
    }

    private Alert findAlertOrThrow(Long id) {
        return alertRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Alert not found with id: " + id));
    }

    private void verifyMeterOwnershipIfUser(Long meterId, Long requesterUserId, String requesterRole, String errorMsg) {
        if ("USER".equalsIgnoreCase(requesterRole) && requesterUserId != null) {
            try {
                MeterDto meter = meterClient.getMeterById(meterId);
                if (meter == null || meter.getUserId() == null || !meter.getUserId().equals(requesterUserId)) {
                    throw new ForbiddenException(errorMsg);
                }
            } catch (ForbiddenException fe) {
                throw fe;
            } catch (Exception e) {
                throw new ForbiddenException(errorMsg);
            }
        }
    }

    private AlertResponse toAlertResponse(Alert alert) {
        return new AlertResponse(
                alert.getId(),
                alert.getMeterId(),
                alert.getThreshold(),
                alert.getActualConsumption(),
                alert.getMessage(),
                alert.getStatus(),
                alert.getCreatedAt(),
                alert.getResolutionNotes(),
                alert.getResolvedAt(),
                alert.getUsageId(),
                alert.getType(),
                alert.getSeverity()
        );
    }

    private ThresholdConfigDto toThresholdDto(ThresholdConfig config) {
        return new ThresholdConfigDto(
                config.getId(),
                config.getMeterId(),
                config.getMaxConsumptionKwh(),
                config.getUpdatedBy(),
                config.getUpdatedAt()
        );
    }
}
