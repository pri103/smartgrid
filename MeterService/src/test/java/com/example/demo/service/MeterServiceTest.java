package com.example.demo.service;

import com.example.demo.client.AlertClient;
import com.example.demo.dto.AlertRequestDto;
import com.example.demo.dto.MeterDto;
import com.example.demo.dto.MeterReadingDto;
import com.example.demo.dto.MeterReadingRequest;
import com.example.demo.dto.MeterRequest;
import com.example.demo.exception.ConflictException;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.model.Meter;
import com.example.demo.model.MeterReading;
import com.example.demo.repository.MeterReadingRepository;
import com.example.demo.repository.MeterRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MeterServiceTest {

    @Mock
    private MeterRepository meterRepository;

    @Mock
    private MeterReadingRepository meterReadingRepository;

    @Mock
    private AlertClient alertClient;

    @InjectMocks
    private MeterService meterService;

    private Meter sampleMeter;

    @BeforeEach
    void setUp() {
        sampleMeter = new Meter("M001", "Substation Alpha", "GridPulse Ops", "ACTIVE", 40.0);
        sampleMeter.setMeterId(1L);
    }

    @Test
    @DisplayName("registerMeter: creates new meter DTO when meterNumber is unique")
    void registerMeter_success() {
        MeterRequest request = new MeterRequest("M002", "Substation Beta", "Apex", "ACTIVE", 60.0);
        when(meterRepository.existsByMeterNumber("M002")).thenReturn(false);
        when(meterRepository.save(any(Meter.class))).thenAnswer(inv -> {
            Meter m = inv.getArgument(0);
            m.setMeterId(2L);
            return m;
        });

        MeterDto created = meterService.registerMeter(request);

        assertThat(created).isNotNull();
        assertThat(created.getMeterId()).isEqualTo(2L);
        assertThat(created.getMeterNumber()).isEqualTo("M002");
        assertThat(created.getThreshold()).isEqualTo(60.0);
        verify(meterRepository).save(any(Meter.class));
    }

    @Test
    @DisplayName("registerMeter: throws ConflictException when meterNumber already exists")
    void registerMeter_duplicateMeterNumber_throwsException() {
        MeterRequest request = new MeterRequest("M001", "Substation Alpha", "GridPulse Ops", "ACTIVE", 40.0);
        when(meterRepository.existsByMeterNumber("M001")).thenReturn(true);

        assertThatThrownBy(() -> meterService.registerMeter(request))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already exists");

        verify(meterRepository, never()).save(any(Meter.class));
    }

    @Test
    @DisplayName("getMeterById: returns meter DTO when valid id exists")
    void getMeterById_success() {
        when(meterRepository.findById(1L)).thenReturn(Optional.of(sampleMeter));

        MeterDto found = meterService.getMeterById(1L);

        assertThat(found).isNotNull();
        assertThat(found.getMeterId()).isEqualTo(1L);
        assertThat(found.getMeterNumber()).isEqualTo("M001");
    }

    @Test
    @DisplayName("getMeterById: throws ResourceNotFoundException when id does not exist")
    void getMeterById_notFound_throwsException() {
        when(meterRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> meterService.getMeterById(999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Meter not found with id: 999");
    }

    @Test
    @DisplayName("recordReading: saves reading without alert when consumption is below threshold")
    void recordReading_normalConsumption_noAlert() {
        when(meterRepository.findById(1L)).thenReturn(Optional.of(sampleMeter));
        MeterReadingRequest readingReq = new MeterReadingRequest(1L, LocalDateTime.now(), 25.0);

        when(meterReadingRepository.save(any(MeterReading.class))).thenAnswer(inv -> {
            MeterReading r = inv.getArgument(0);
            r.setId(101L);
            return r;
        });

        MeterReadingDto saved = meterService.recordReading(1L, readingReq);

        assertThat(saved).isNotNull();
        assertThat(saved.getMeterId()).isEqualTo(1L);
        assertThat(saved.getConsumption()).isEqualTo(25.0);
        verify(alertClient, never()).createAlert(any());
    }

    @Test
    @DisplayName("recordReading: creates automated alert when consumption exceeds meter threshold")
    void recordReading_thresholdBreached_invokesAlertClient() {
        when(meterRepository.findById(1L)).thenReturn(Optional.of(sampleMeter));
        MeterReadingRequest readingReq = new MeterReadingRequest(1L, LocalDateTime.now(), 65.5);

        when(meterReadingRepository.save(any(MeterReading.class))).thenAnswer(inv -> {
            MeterReading r = inv.getArgument(0);
            r.setId(102L);
            return r;
        });

        MeterReadingDto saved = meterService.recordReading(1L, readingReq);

        assertThat(saved).isNotNull();
        assertThat(saved.getConsumption()).isEqualTo(65.5);

        ArgumentCaptor<AlertRequestDto> alertCaptor = ArgumentCaptor.forClass(AlertRequestDto.class);
        verify(alertClient, times(1)).createAlert(alertCaptor.capture());

        AlertRequestDto capturedAlert = alertCaptor.getValue();
        assertThat(capturedAlert.getMeterId()).isEqualTo(1L);
        assertThat(capturedAlert.getThreshold()).isEqualTo(40.0);
        assertThat(capturedAlert.getActualConsumption()).isEqualTo(65.5);
        assertThat(capturedAlert.getStatus()).isEqualTo("OPEN");
        assertThat(capturedAlert.getMessage()).contains("Critical Overload");
    }

    @Test
    @DisplayName("recordReading: throws ResourceNotFoundException when meter ID is invalid before saving")
    void recordReading_invalidMeterId_throwsException() {
        when(meterRepository.findById(999L)).thenReturn(Optional.empty());
        MeterReadingRequest readingReq = new MeterReadingRequest(999L, LocalDateTime.now(), 20.0);

        assertThatThrownBy(() -> meterService.recordReading(999L, readingReq))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Meter not found with id: 999");

        verify(meterReadingRepository, never()).save(any());
        verify(alertClient, never()).createAlert(any());
    }
}
