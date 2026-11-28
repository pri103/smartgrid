package com.example.demo.client;

import com.example.demo.dto.AlertRequestDto;
import com.example.demo.dto.AlertResponseDto;
import com.example.demo.dto.MeterDto;
import com.example.demo.dto.MeterReadingDto;
import com.example.demo.dto.UsageRequest;
import com.example.demo.exception.ForbiddenException;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.exception.ServiceUnavailableException;
import com.example.demo.model.UsageRecord;
import com.example.demo.repository.UsageRepository;
import com.example.demo.service.UsageService;
import feign.FeignException;
import feign.Request;
import feign.RequestTemplate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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
class CircuitBreakerFallbackTest {

    @Mock
    private UsageRepository usageRepository;

    @Mock
    private MeterClient meterClient;

    @Mock
    private AlertClient alertClient;

    @InjectMocks
    private UsageService usageService;

    private final MeterClientFallbackFactory meterFallbackFactory = new MeterClientFallbackFactory();
    private final AlertClientFallbackFactory alertFallbackFactory = new AlertClientFallbackFactory();

    @Test
    @DisplayName("MeterClientFallbackFactory maps 404, 403, and service outage cleanly")
    void meterFallback_mapsExceptionsAndEmptyLists() {
        Request req = Request.create(Request.HttpMethod.GET, "/meters/1", Collections.emptyMap(), null, new RequestTemplate());

        MeterClient notFoundClient = meterFallbackFactory.create(new FeignException.NotFound("Not found", req, null, null));
        assertThatThrownBy(() -> notFoundClient.getMeterById(1L)).isInstanceOf(ResourceNotFoundException.class);

        MeterClient forbiddenClient = meterFallbackFactory.create(new FeignException.Forbidden("Forbidden", req, null, null));
        assertThatThrownBy(() -> forbiddenClient.getMeterById(1L)).isInstanceOf(ForbiddenException.class);

        MeterClient downClient = meterFallbackFactory.create(new RuntimeException("Connection refused"));
        assertThatThrownBy(() -> downClient.getMeterById(1L)).isInstanceOf(ServiceUnavailableException.class);
        assertThat(downClient.getAllMeters()).isEmpty();
        assertThat(downClient.getMetersByUserId(1L)).isEmpty();
        assertThat(downClient.getReadingsForMeter(1L)).isEmpty();
    }

    @Test
    @DisplayName("AlertClientFallbackFactory returns DEFERRED alert preserving usageId, type, and severity")
    void alertFallback_returnsDeferredResponse() {
        AlertClient fallbackClient = alertFallbackFactory.create(new RuntimeException("ALERT-SERVICE down"));
        AlertRequestDto req = new AlertRequestDto(1L, 50.0, 75.0, "Overload", "OPEN");
        req.setUsageId(88L);
        req.setType("OVERLOAD");
        req.setSeverity("HIGH");

        AlertResponseDto res = fallbackClient.createAlert(req);

        assertThat(res.getStatus()).isEqualTo("DEFERRED");
        assertThat(res.getMeterId()).isEqualTo(1L);
        assertThat(res.getUsageId()).isEqualTo(88L);
        assertThat(res.getType()).isEqualTo("OVERLOAD");
        assertThat(res.getSeverity()).isEqualTo("HIGH");
        assertThat(fallbackClient.getAllAlerts()).isEmpty();
        assertThat(fallbackClient.getAlertsByStatus("OPEN")).isEmpty();
    }

    @Test
    @DisplayName("recordUsage: enforces ownership for USER and still persists usage when ALERT-SERVICE fails")
    void recordUsage_ownershipCheckAndAlertFallbackResilience() {
        MeterDto otherUsersMeter = new MeterDto(1L, "M001", "Substation", "Priya", "ACTIVE", 50.0, 14L);
        when(meterClient.getMeterById(1L)).thenReturn(otherUsersMeter);

        assertThatThrownBy(() -> usageService.recordUsage(new UsageRequest(1L, 30.0, LocalDateTime.now()), 99L, "USER"))
                .isInstanceOf(ForbiddenException.class);
        verify(usageRepository, never()).save(any());

        when(usageRepository.save(any(UsageRecord.class))).thenAnswer(inv -> {
            UsageRecord r = inv.getArgument(0);
            r.setId(500L);
            return r;
        });
        when(alertClient.createAlert(any())).thenThrow(new RuntimeException("ALERT-SERVICE unavailable"));

        MeterReadingDto saved = usageService.recordUsage(new UsageRequest(1L, 70.0, LocalDateTime.now()), 14L, "USER");
        assertThat(saved.getId()).isEqualTo(500L);
        assertThat(saved.getConsumption()).isEqualTo(70.0);
        verify(usageRepository, times(1)).save(any(UsageRecord.class));
        verify(alertClient, times(1)).createAlert(any(AlertRequestDto.class));
    }
}
