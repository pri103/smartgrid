package com.example.demo.repository;

import com.example.demo.model.Alert;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class AlertDataModelIntegrationTest {

    @Autowired
    private AlertRepository alertRepository;

    @Test
    @DisplayName("Alert persists typed anomaly fields and links to meterId and usageId")
    void alert_persistsTypedAnomalyAndUsageLink() {
        Alert alert = new Alert(1L, 50.0, 82.0, "Voltage drop anomaly", "OPEN");
        alert.setUsageId(1L);
        alert.setType("LOW_VOLTAGE");
        alert.setSeverity("CRITICAL");

        Alert saved = alertRepository.saveAndFlush(alert);

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getMeterId()).isEqualTo(1L);
        assertThat(saved.getUsageId()).isEqualTo(1L);
        assertThat(saved.getType()).isEqualTo("LOW_VOLTAGE");
        assertThat(saved.getSeverity()).isEqualTo("CRITICAL");
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(alertRepository.existsByUsageIdAndType(1L, "LOW_VOLTAGE")).isTrue();
        assertThat(alertRepository.findByUsageIdOrderByCreatedAtDesc(1L)).hasSize(1);
    }
}
