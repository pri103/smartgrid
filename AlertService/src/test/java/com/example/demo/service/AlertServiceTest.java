package com.example.demo.service;

import com.example.demo.client.MeterClient;
import com.example.demo.dto.AlertRequest;
import com.example.demo.dto.AlertResponse;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.model.Alert;
import com.example.demo.repository.AlertRepository;
import com.example.demo.repository.ThresholdConfigRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AlertServiceTest {

    @Mock
    private AlertRepository alertRepository;

    @Mock
    private ThresholdConfigRepository thresholdConfigRepository;

    @Mock
    private MeterClient meterClient;

    @InjectMocks
    private AlertService alertService;

    private Alert sampleAlert;

    @BeforeEach
    void setUp() {
        sampleAlert = new Alert(1L, 40.0, 58.2, "Threshold breached", "OPEN");
        sampleAlert.setId(10L);
    }

    @Test
    @DisplayName("createAlert: saves alert with provided telemetry and returns DTO")
    void createAlert_success() {
        AlertRequest request = new AlertRequest(1L, 40.0, 58.2, "Manual check", "OPEN");

        when(alertRepository.save(any(Alert.class))).thenAnswer(inv -> {
            Alert a = inv.getArgument(0);
            a.setId(11L);
            return a;
        });

        AlertResponse created = alertService.createAlert(request);

        assertThat(created).isNotNull();
        assertThat(created.getId()).isEqualTo(11L);
        assertThat(created.getMeterId()).isEqualTo(1L);
        assertThat(created.getActualConsumption()).isEqualTo(58.2);
        assertThat(created.getStatus()).isEqualTo("OPEN");
        verify(alertRepository).save(any(Alert.class));
    }

    @Test
    @DisplayName("acknowledgeAlert: updates alert status to ACKNOWLEDGED")
    void acknowledgeAlert_success() {
        when(alertRepository.findById(10L)).thenReturn(Optional.of(sampleAlert));
        when(alertRepository.save(any(Alert.class))).thenAnswer(inv -> inv.getArgument(0));

        AlertResponse updated = alertService.acknowledgeAlert(10L);

        assertThat(updated.getStatus()).isEqualTo("ACKNOWLEDGED");
        verify(alertRepository).save(sampleAlert);
    }

    @Test
    @DisplayName("resolveAlert: updates alert status to RESOLVED")
    void resolveAlert_success() {
        when(alertRepository.findById(10L)).thenReturn(Optional.of(sampleAlert));
        when(alertRepository.save(any(Alert.class))).thenAnswer(inv -> inv.getArgument(0));

        AlertResponse updated = alertService.resolveAlert(10L);

        assertThat(updated.getStatus()).isEqualTo("RESOLVED");
        verify(alertRepository).save(sampleAlert);
    }

    @Test
    @DisplayName("getAlertById: throws ResourceNotFoundException when id does not exist")
    void getAlertById_notFound_throwsException() {
        when(alertRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> alertService.getAlertById(999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Alert not found with id: 999");
    }

    @Test
    @DisplayName("createAlert: returns existing alert when same usageId and type already exist")
    void createAlert_duplicateUsageAndType_preventsDuplicate() {
        Alert existing = new Alert(1L, 50.0, 75.0, "Existing spike", "OPEN");
        existing.setId(99L);
        existing.setUsageId(500L);
        existing.setType("SPIKE");
        existing.setSeverity("HIGH");

        AlertRequest request = new AlertRequest(1L, 50.0, 75.0, "Duplicate spike", "OPEN");
        request.setUsageId(500L);
        request.setType("SPIKE");
        request.setSeverity("HIGH");

        when(alertRepository.findFirstByUsageIdAndTypeOrderByCreatedAtDesc(500L, "SPIKE"))
                .thenReturn(Optional.of(existing));

        AlertResponse result = alertService.createAlert(request);

        assertThat(result.getId()).isEqualTo(99L);
        verify(alertRepository, never()).save(any(Alert.class));
    }
}
