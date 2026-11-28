package com.example.demo.service;

import com.example.demo.client.AlertClient;
import com.example.demo.client.MeterClient;
import com.example.demo.dto.AlertRequestDto;
import com.example.demo.dto.AnomalyReportDto;
import com.example.demo.dto.ForecastResponseDto;
import com.example.demo.dto.MeterDto;
import com.example.demo.dto.MeterReadingDto;
import com.example.demo.dto.UsageRequest;
import com.example.demo.dto.UsageResponse;
import com.example.demo.model.UsageRecord;
import com.example.demo.repository.UsageRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AnomalyAndForecastTest {

    @Mock
    private UsageRepository usageRepository;

    @Mock
    private MeterClient meterClient;

    @Mock
    private AlertClient alertClient;

    @InjectMocks
    private UsageService usageService;

    private MeterDto meter;

    @BeforeEach
    void setUp() {
        meter = new MeterDto(1L, "M001", "Substation Alpha", "Priya", "ACTIVE", 50.0, 14L);
    }

    @Test
    @DisplayName("Normal consumption with steady history triggers zero alerts")
    void normalConsumption_noAlert() {
        LocalDateTime now = LocalDateTime.now();
        List<UsageRecord> history = List.of(
                new UsageRecord(1L, now.minusDays(5), 20.0, 230.0),
                new UsageRecord(1L, now.minusDays(4), 21.0, 230.0),
                new UsageRecord(1L, now.minusDays(3), 19.5, 229.0),
                new UsageRecord(1L, now.minusDays(2), 20.5, 231.0),
                new UsageRecord(1L, now.minusDays(1), 20.0, 230.0)
        );
        when(meterClient.getMeterById(1L)).thenReturn(meter);
        when(usageRepository.findByMeterIdOrderByTimestampDesc(1L)).thenReturn(history);
        when(usageRepository.save(any(UsageRecord.class))).thenAnswer(inv -> {
            UsageRecord r = inv.getArgument(0);
            r.setId(100L);
            return r;
        });

        MeterReadingDto result = usageService.recordUsage(new UsageRequest(1L, 21.5, now, 230.0));

        assertThat(result.getAnomalyDetected()).isFalse();
        assertThat(result.getAnomalies()).isEmpty();
        verify(alertClient, never()).createAlert(any());
    }

    @Test
    @DisplayName("Overload reading creates OVERLOAD alert with usageId and severity")
    void overload_createsOverloadAlert() {
        when(meterClient.getMeterById(1L)).thenReturn(meter);
        when(usageRepository.findByMeterIdOrderByTimestampDesc(1L)).thenReturn(List.of());
        when(usageRepository.save(any(UsageRecord.class))).thenAnswer(inv -> {
            UsageRecord r = inv.getArgument(0);
            r.setId(101L);
            return r;
        });

        MeterReadingDto result = usageService.recordUsage(new UsageRequest(1L, 82.0, LocalDateTime.now(), 230.0));

        assertThat(result.getAnomalyDetected()).isTrue();
        assertThat(result.getAnomalies()).extracting("type").containsExactly("OVERLOAD");

        ArgumentCaptor<AlertRequestDto> captor = ArgumentCaptor.forClass(AlertRequestDto.class);
        verify(alertClient, times(1)).createAlert(captor.capture());
        AlertRequestDto sent = captor.getValue();
        assertThat(sent.getMeterId()).isEqualTo(1L);
        assertThat(sent.getUsageId()).isEqualTo(101L);
        assertThat(sent.getType()).isEqualTo("OVERLOAD");
        assertThat(sent.getSeverity()).isEqualTo("CRITICAL");
        assertThat(sent.getStatus()).isEqualTo("OPEN");
    }

    @Test
    @DisplayName("Statistical Z-score spike below threshold triggers SPIKE alert")
    void statisticalSpike_createsSpikeAlert() {
        LocalDateTime now = LocalDateTime.now();
        List<UsageRecord> history = List.of(
                new UsageRecord(1L, now.minusDays(5), 18.0, 230.0),
                new UsageRecord(1L, now.minusDays(4), 19.0, 230.0),
                new UsageRecord(1L, now.minusDays(3), 17.5, 230.0),
                new UsageRecord(1L, now.minusDays(2), 18.5, 230.0),
                new UsageRecord(1L, now.minusDays(1), 19.0, 230.0)
        );
        when(meterClient.getMeterById(1L)).thenReturn(meter);
        when(usageRepository.findByMeterIdOrderByTimestampDesc(1L)).thenReturn(history);
        when(usageRepository.save(any(UsageRecord.class))).thenAnswer(inv -> {
            UsageRecord r = inv.getArgument(0);
            r.setId(102L);
            return r;
        });

        // 42.0 is below meter threshold (50.0) yet > 2.5 std devs above ~18.4 kWh baseline
        MeterReadingDto result = usageService.recordUsage(new UsageRequest(1L, 42.0, now, 230.0));

        assertThat(result.getAnomalyDetected()).isTrue();
        assertThat(result.getAnomalies()).extracting("type").containsExactly("SPIKE");
        assertThat(result.getAnomalies().get(0).getzScore()).isGreaterThanOrEqualTo(2.5);

        ArgumentCaptor<AlertRequestDto> captor = ArgumentCaptor.forClass(AlertRequestDto.class);
        verify(alertClient, times(1)).createAlert(captor.capture());
        assertThat(captor.getValue().getType()).isEqualTo("SPIKE");
        assertThat(captor.getValue().getUsageId()).isEqualTo(102L);
    }

    @Test
    @DisplayName("Low voltage reading triggers LOW_VOLTAGE alert")
    void lowVoltage_createsLowVoltageAlert() {
        when(meterClient.getMeterById(1L)).thenReturn(meter);
        when(usageRepository.findByMeterIdOrderByTimestampDesc(1L)).thenReturn(List.of());
        when(usageRepository.save(any(UsageRecord.class))).thenAnswer(inv -> {
            UsageRecord r = inv.getArgument(0);
            r.setId(103L);
            return r;
        });

        MeterReadingDto result = usageService.recordUsage(new UsageRequest(1L, 25.0, LocalDateTime.now(), 175.0));

        assertThat(result.getAnomalyDetected()).isTrue();
        assertThat(result.getAnomalies()).extracting("type").containsExactly("LOW_VOLTAGE");

        ArgumentCaptor<AlertRequestDto> captor = ArgumentCaptor.forClass(AlertRequestDto.class);
        verify(alertClient, times(1)).createAlert(captor.capture());
        assertThat(captor.getValue().getType()).isEqualTo("LOW_VOLTAGE");
        assertThat(captor.getValue().getSeverity()).isEqualTo("HIGH");
    }

    @Test
    @DisplayName("Tamper condition (zero voltage with active consumption) triggers TAMPER alert")
    void tamper_createsTamperAlert() {
        when(meterClient.getMeterById(1L)).thenReturn(meter);
        when(usageRepository.findByMeterIdOrderByTimestampDesc(1L)).thenReturn(List.of());
        when(usageRepository.save(any(UsageRecord.class))).thenAnswer(inv -> {
            UsageRecord r = inv.getArgument(0);
            r.setId(104L);
            return r;
        });

        MeterReadingDto result = usageService.recordUsage(new UsageRequest(1L, 18.0, LocalDateTime.now(), 0.0));

        assertThat(result.getAnomalyDetected()).isTrue();
        assertThat(result.getAnomalies()).extracting("type").containsExactly("TAMPER");
        verify(alertClient, times(1)).createAlert(any(AlertRequestDto.class));
    }

    @Test
    @DisplayName("Insufficient historical data (< 5 readings) prevents false-positive SPIKE alerts")
    void insufficientHistory_noFalsePositiveSpike() {
        LocalDateTime now = LocalDateTime.now();
        List<UsageRecord> shortHistory = List.of(
                new UsageRecord(1L, now.minusDays(2), 15.0, 230.0),
                new UsageRecord(1L, now.minusDays(1), 16.0, 230.0)
        );
        when(meterClient.getMeterById(1L)).thenReturn(meter);
        when(usageRepository.findByMeterIdOrderByTimestampDesc(1L)).thenReturn(shortHistory);
        when(usageRepository.save(any(UsageRecord.class))).thenAnswer(inv -> {
            UsageRecord r = inv.getArgument(0);
            r.setId(105L);
            return r;
        });

        MeterReadingDto result = usageService.recordUsage(new UsageRequest(1L, 38.0, now, 230.0));

        assertThat(result.getAnomalyDetected()).isFalse();
        assertThat(result.getAnomalies()).isEmpty();
        verify(alertClient, never()).createAlert(any());

        AnomalyReportDto report = usageService.getAnomaliesForMeter(1L, 14L, "USER");
        assertThat(report.isSufficientHistoricalData()).isFalse();
    }

    @Test
    @DisplayName("Alert Service unavailable does not abort usage persistence")
    void alertServiceUnavailable_usageStillSaved() {
        when(meterClient.getMeterById(1L)).thenReturn(meter);
        when(usageRepository.findByMeterIdOrderByTimestampDesc(1L)).thenReturn(List.of());
        when(usageRepository.save(any(UsageRecord.class))).thenAnswer(inv -> {
            UsageRecord r = inv.getArgument(0);
            r.setId(106L);
            return r;
        });
        when(alertClient.createAlert(any())).thenThrow(new RuntimeException("ALERT-SERVICE down"));

        MeterReadingDto result = usageService.recordUsage(new UsageRequest(1L, 72.0, LocalDateTime.now(), 180.0));

        assertThat(result.getId()).isEqualTo(106L);
        assertThat(result.getAnomalyDetected()).isTrue();
        assertThat(result.getAnomalies()).extracting("type").containsExactlyInAnyOrder("OVERLOAD", "LOW_VOLTAGE");
        verify(usageRepository, times(1)).save(any(UsageRecord.class));
        verify(alertClient, times(2)).createAlert(any(AlertRequestDto.class));
    }

    @Test
    @DisplayName("Forecasting computes next-day prediction from historical usage and handles insufficient history")
    void forecasting_andDailyMonthlyReports() {
        LocalDateTime now = LocalDateTime.now();
        List<UsageRecord> history = List.of(
                new UsageRecord(1L, now.minusDays(4), 30.0, 230.0),
                new UsageRecord(1L, now.minusDays(3), 34.0, 230.0),
                new UsageRecord(1L, now.minusDays(2), 38.0, 230.0),
                new UsageRecord(1L, now.minusDays(1), 42.0, 230.0)
        );
        when(meterClient.getMeterById(1L)).thenReturn(meter);
        when(usageRepository.findByMeterIdOrderByTimestampDesc(1L)).thenReturn(history);

        ForecastResponseDto forecast = usageService.getNextDayForecast(1L, 14L, "USER");
        assertThat(forecast.isSufficientData()).isTrue();
        assertThat(forecast.getMethod()).isEqualTo("WEIGHTED_MOVING_AVERAGE_WITH_LINEAR_TREND");
        assertThat(forecast.getPredictedConsumption()).isGreaterThan(38.0);
        assertThat(forecast.getConfidenceHigh()).isGreaterThanOrEqualTo(forecast.getPredictedConsumption());
        assertThat(forecast.getDataPointsUsed()).isEqualTo(4);

        // Insufficient history (< 3 days)
        when(usageRepository.findByMeterIdOrderByTimestampDesc(1L)).thenReturn(List.of(
                new UsageRecord(1L, now.minusDays(1), 28.0, 230.0)
        ));
        ForecastResponseDto limited = usageService.getNextDayForecast(1L, 14L, "USER");
        assertThat(limited.isSufficientData()).isFalse();
        assertThat(limited.getPredictedConsumption()).isEqualTo(28.0);

        // Daily and monthly report queries
        when(usageRepository.findByMeterIdAndTimestampBetweenOrderByTimestampDesc(eq(1L), any(), any()))
                .thenReturn(history);
        when(usageRepository.sumConsumptionByMeterIdAndTimestampBetween(eq(1L), any(), any())).thenReturn(144.0);
        when(usageRepository.avgConsumptionByMeterIdAndTimestampBetween(eq(1L), any(), any())).thenReturn(36.0);
        when(usageRepository.maxConsumptionByMeterIdAndTimestampBetween(eq(1L), any(), any())).thenReturn(42.0);
        when(usageRepository.minConsumptionByMeterIdAndTimestampBetween(eq(1L), any(), any())).thenReturn(30.0);

        UsageResponse daily = usageService.getDailyUsage(1L, 14L, "USER");
        UsageResponse monthly = usageService.getMonthlyUsage(1L, 14L, "USER");
        assertThat(daily.getTotalConsumption()).isEqualTo(144.0);
        assertThat(monthly.getAverageConsumption()).isEqualTo(36.0);
    }
}
