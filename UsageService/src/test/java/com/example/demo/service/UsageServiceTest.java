package com.example.demo.service;

import com.example.demo.client.AlertClient;
import com.example.demo.client.MeterClient;
import com.example.demo.dto.AlertRequestDto;
import com.example.demo.dto.MeterDto;
import com.example.demo.dto.MeterReadingDto;
import com.example.demo.dto.UsageRequest;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.model.UsageRecord;
import com.example.demo.repository.UsageRepository;
import feign.FeignException;
import feign.Request;
import feign.RequestTemplate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UsageServiceTest {

    @Mock
    private UsageRepository usageRepository;

    @Mock
    private MeterClient meterClient;

    @Mock
    private AlertClient alertClient;

    @InjectMocks
    private UsageService usageService;

    private MeterDto sampleMeterDto;

    @BeforeEach
    void setUp() {
        sampleMeterDto = new MeterDto(1L, "M001", "Substation Alpha", "GridPulse Ops", "ACTIVE", 50.0);
    }

    @Test
    @DisplayName("recordUsage: saves reading under threshold without triggering alert")
    void recordUsage_normalConsumption_noAlert() {
        when(meterClient.getMeterById(1L)).thenReturn(sampleMeterDto);

        when(usageRepository.save(any(UsageRecord.class))).thenAnswer(inv -> {
            UsageRecord r = inv.getArgument(0);
            r.setId(10L);
            return r;
        });

        UsageRequest request = new UsageRequest(1L, 32.5, LocalDateTime.now());
        MeterReadingDto saved = usageService.recordUsage(request);

        assertThat(saved).isNotNull();
        assertThat(saved.getMeterId()).isEqualTo(1L);
        assertThat(saved.getConsumption()).isEqualTo(32.5);
        verify(alertClient, never()).createAlert(any());
    }

    @Test
    @DisplayName("recordUsage: creates alert via AlertClient when consumption exceeds meter threshold")
    void recordUsage_thresholdBreached_createsAlert() {
        when(meterClient.getMeterById(1L)).thenReturn(sampleMeterDto);

        when(usageRepository.save(any(UsageRecord.class))).thenAnswer(inv -> {
            UsageRecord r = inv.getArgument(0);
            r.setId(11L);
            return r;
        });

        UsageRequest request = new UsageRequest(1L, 75.0, LocalDateTime.now());
        MeterReadingDto saved = usageService.recordUsage(request);

        assertThat(saved).isNotNull();
        assertThat(saved.getConsumption()).isEqualTo(75.0);

        ArgumentCaptor<AlertRequestDto> captor = ArgumentCaptor.forClass(AlertRequestDto.class);
        verify(alertClient, times(1)).createAlert(captor.capture());

        AlertRequestDto alert = captor.getValue();
        assertThat(alert.getMeterId()).isEqualTo(1L);
        assertThat(alert.getThreshold()).isEqualTo(50.0);
        assertThat(alert.getActualConsumption()).isEqualTo(75.0);
        assertThat(alert.getMessage()).contains("Critical Overload");
    }

    @Test
    @DisplayName("recordUsage: throws ResourceNotFoundException when meter does not exist in MeterService")
    void recordUsage_meterNotFound_throwsException() {
        Request feignReq = Request.create(Request.HttpMethod.GET, "/meters/999", Collections.emptyMap(), null, new RequestTemplate());
        when(meterClient.getMeterById(999L)).thenThrow(new FeignException.NotFound("Meter not found", feignReq, null, null));

        UsageRequest request = new UsageRequest(999L, 20.0, LocalDateTime.now());

        assertThatThrownBy(() -> usageService.recordUsage(request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Meter not found with id: 999");

        verify(usageRepository, never()).save(any());
        verify(alertClient, never()).createAlert(any());
    }
}
