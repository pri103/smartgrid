package com.example.demo.service;

import com.example.demo.client.AlertClient;
import com.example.demo.dto.AlertRequestDto;
import com.example.demo.dto.MeterDto;
import com.example.demo.dto.MeterReadingDto;
import com.example.demo.dto.MeterReadingRequest;
import com.example.demo.dto.MeterRequest;
import com.example.demo.dto.MeterUpdateRequest;
import com.example.demo.exception.ConflictException;
import com.example.demo.exception.ForbiddenException;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.model.Meter;
import com.example.demo.model.MeterReading;
import com.example.demo.repository.MeterReadingRepository;
import com.example.demo.repository.MeterRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class MeterService {

    private static final Logger log = LoggerFactory.getLogger(MeterService.class);

    private final MeterRepository meterRepository;
    private final MeterReadingRepository meterReadingRepository;
    private final AlertClient alertClient;

    public MeterService(MeterRepository meterRepository,
                        MeterReadingRepository meterReadingRepository,
                        AlertClient alertClient) {
        this.meterRepository = meterRepository;
        this.meterReadingRepository = meterReadingRepository;
        this.alertClient = alertClient;
    }

    @Transactional
    public MeterDto registerMeter(MeterRequest request) {
        if (meterRepository.existsByMeterNumber(request.getMeterNumber())) {
            throw new ConflictException("Meter with number " + request.getMeterNumber() + " already exists");
        }

        Double threshold = (request.getThreshold() != null && request.getThreshold() > 0)
                ? request.getThreshold()
                : 50.0;

        Meter meter = new Meter(
                request.getMeterNumber(),
                request.getLocation(),
                request.getOwner(),
                request.getStatus(),
                threshold,
                request.getUserId()
        );
        if (request.getInstalledDate() != null) {
            meter.setInstalledDate(request.getInstalledDate());
        }

        return toMeterDto(meterRepository.save(meter));
    }

    @Transactional(readOnly = true)
    public List<MeterDto> getAllMeters() {
        return meterRepository.findAll().stream().map(this::toMeterDto).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<MeterDto> getAllMeters(Long requesterUserId, String requesterRole) {
        if ("USER".equalsIgnoreCase(requesterRole) && requesterUserId != null) {
            return meterRepository.findByUserIdOrderByMeterIdAsc(requesterUserId).stream()
                    .map(this::toMeterDto)
                    .collect(Collectors.toList());
        }
        return getAllMeters();
    }

    @Transactional(readOnly = true)
    public List<MeterDto> getMetersByUserId(Long userId) {
        return meterRepository.findByUserIdOrderByMeterIdAsc(userId).stream()
                .map(this::toMeterDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public MeterDto getMeterById(Long id) {
        return toMeterDto(findMeterOrThrow(id));
    }

    @Transactional(readOnly = true)
    public MeterDto getMeterById(Long id, Long requesterUserId, String requesterRole) {
        Meter meter = findMeterOrThrow(id);
        if ("USER".equalsIgnoreCase(requesterRole) && requesterUserId != null) {
            if (meter.getUserId() == null || !meter.getUserId().equals(requesterUserId)) {
                throw new ForbiddenException("Access denied: You do not have permission to view meter #" + id);
            }
        }
        return toMeterDto(meter);
    }

    @Transactional(readOnly = true)
    public MeterDto getMeterByNumber(String meterNumber) {
        Meter meter = meterRepository.findByMeterNumber(meterNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Meter not found with number: " + meterNumber));
        return toMeterDto(meter);
    }

    @Transactional
    public MeterDto updateMeter(Long id, MeterUpdateRequest request) {
        Meter meter = findMeterOrThrow(id);

        if (request.getMeterNumber() != null && !request.getMeterNumber().isBlank()
                && !request.getMeterNumber().equals(meter.getMeterNumber())) {
            if (meterRepository.existsByMeterNumber(request.getMeterNumber())) {
                throw new ConflictException("Meter with number " + request.getMeterNumber() + " already exists");
            }
            meter.setMeterNumber(request.getMeterNumber());
        }
        if (request.getLocation() != null && !request.getLocation().isBlank()) {
            meter.setLocation(request.getLocation());
        }
        if (request.getOwner() != null && !request.getOwner().isBlank()) {
            meter.setOwner(request.getOwner());
        }
        if (request.getStatus() != null && !request.getStatus().isBlank()) {
            meter.setStatus(request.getStatus().toUpperCase());
        }
        if (request.getThreshold() != null && request.getThreshold() > 0) {
            meter.setThreshold(request.getThreshold());
        }
        if (request.getUserId() != null) {
            meter.setUserId(request.getUserId());
        }
        if (request.getInstalledDate() != null) {
            meter.setInstalledDate(request.getInstalledDate());
        }

        return toMeterDto(meterRepository.save(meter));
    }

    @Transactional
    public MeterDto assignMeter(Long id, Long userId, String ownerName) {
        Meter meter = findMeterOrThrow(id);
        meter.setUserId(userId);
        if (ownerName != null && !ownerName.isBlank()) {
            meter.setOwner(ownerName);
        }
        return toMeterDto(meterRepository.save(meter));
    }

    @Transactional
    public List<MeterDto> assignBatchMeters(Long userId, String ownerName, List<Long> meterIds) {
        if (meterIds == null || meterIds.isEmpty()) return List.of();
        List<MeterDto> updated = new ArrayList<>();
        for (Long mId : meterIds) {
            Meter m = findMeterOrThrow(mId);
            m.setUserId(userId);
            if (ownerName != null && !ownerName.isBlank()) {
                m.setOwner(ownerName);
            }
            updated.add(toMeterDto(meterRepository.save(m)));
        }
        return updated;
    }

    @Transactional
    public MeterDto updateMeterStatus(Long id, String status) {
        Meter meter = findMeterOrThrow(id);
        meter.setStatus((status != null && !status.isBlank()) ? status.toUpperCase() : "ACTIVE");
        return toMeterDto(meterRepository.save(meter));
    }

    @Transactional
    public void deleteMeter(Long id) {
        Meter meter = findMeterOrThrow(id);
        meterRepository.delete(meter);
    }

    @Transactional
    public MeterReadingDto recordReading(Long meterId, MeterReadingRequest request) {
        Meter meter = findMeterOrThrow(meterId);

        LocalDateTime timestamp = (request.getTimestamp() != null) ? request.getTimestamp() : LocalDateTime.now();

        MeterReading reading = new MeterReading(
                meterId,
                timestamp,
                request.getConsumption()
        );

        MeterReading savedReading = meterReadingRepository.save(reading);

        double threshold = (meter.getThreshold() != null) ? meter.getThreshold() : 50.0;
        if (request.getConsumption() > threshold) {
            try {
                String alertMsg = String.format("Critical Overload: Meter %s (ID: %d) exceeded threshold %.2f kWh with reading %.2f kWh!",
                        meter.getMeterNumber(), meterId, threshold, request.getConsumption());

                AlertRequestDto alertReq = new AlertRequestDto(
                        meterId,
                        threshold,
                        request.getConsumption(),
                        alertMsg,
                        "OPEN"
                );
                alertReq.setType("OVERLOAD");
                alertReq.setSeverity("HIGH");

                alertClient.createAlert(alertReq);
                log.info("Automatically generated alert for meter {} (reading: {}, threshold: {})",
                        meterId, request.getConsumption(), threshold);
            } catch (Exception e) {
                log.error("Failed to post alert to ALERT-SERVICE for meter {}: {}", meterId, e.getMessage());
            }
        }

        return toReadingDto(savedReading);
    }

    @Transactional(readOnly = true)
    public List<MeterReadingDto> getReadingsForMeter(Long meterId) {
        findMeterOrThrow(meterId);
        return meterReadingRepository.findByMeterIdOrderByTimestampDesc(meterId).stream()
                .map(this::toReadingDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<MeterReadingDto> getReadingsForMeterWithRange(Long meterId, LocalDateTime from, LocalDateTime to) {
        findMeterOrThrow(meterId);
        List<MeterReading> list = (from != null && to != null)
                ? meterReadingRepository.findByMeterIdAndTimestampBetweenOrderByTimestampDesc(meterId, from, to)
                : meterReadingRepository.findByMeterIdOrderByTimestampDesc(meterId);
        return list.stream().map(this::toReadingDto).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<MeterReadingDto> getAllReadings() {
        return meterReadingRepository.findAllByOrderByTimestampDesc().stream()
                .map(this::toReadingDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getMeterStats() {
        return getMeterStats(null, null);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getMeterStats(Long requesterUserId, String requesterRole) {
        List<MeterDto> meters = getAllMeters(requesterUserId, requesterRole);
        long activeCount = meters.stream().filter(m -> "ACTIVE".equalsIgnoreCase(m.getStatus())).count();
        long inactiveCount = meters.size() - activeCount;

        Map<String, Object> stats = new HashMap<>();
        stats.put("totalMeters", meters.size());
        stats.put("activeMeters", activeCount);
        stats.put("inactiveMeters", inactiveCount);
        return stats;
    }

    private Meter findMeterOrThrow(Long id) {
        return meterRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Meter not found with id: " + id));
    }

    private MeterDto toMeterDto(Meter meter) {
        return new MeterDto(
                meter.getMeterId(),
                meter.getMeterNumber(),
                meter.getLocation(),
                meter.getOwner(),
                meter.getStatus(),
                meter.getThreshold(),
                meter.getUserId(),
                meter.getInstalledDate()
        );
    }

    private MeterReadingDto toReadingDto(MeterReading reading) {
        return new MeterReadingDto(
                reading.getId(),
                reading.getMeterId(),
                reading.getTimestamp(),
                reading.getConsumption()
        );
    }
}
