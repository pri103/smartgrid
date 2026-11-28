package com.example.demo.repository;

import com.example.demo.model.Meter;
import com.example.demo.model.MeterReading;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class MeterDataModelIntegrationTest {

    @Autowired
    private MeterRepository meterRepository;

    @Autowired
    private MeterReadingRepository meterReadingRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    @DisplayName("Meter @PrePersist defaults and MeterReading -> Meter FK relationship work cleanly")
    void meterAndReadingRelationship_persistsAndLinksToMeterId() {
        Meter meter = new Meter();
        meter.setMeterNumber("M-TEST-A1");
        meter.setLocation("Test Substation");
        meter.setOwner("Test Customer");
        meter.setThreshold(55.0);

        Meter savedMeter = meterRepository.saveAndFlush(meter);
        assertThat(savedMeter.getMeterId()).isNotNull();
        assertThat(savedMeter.getStatus()).isEqualTo("ACTIVE");
        assertThat(savedMeter.getInstalledDate()).isEqualTo(LocalDate.now());

        MeterReading reading = new MeterReading(savedMeter.getMeterId(), LocalDateTime.now(), 42.5);
        MeterReading savedReading = meterReadingRepository.saveAndFlush(reading);

        entityManager.clear();

        MeterReading reloaded = meterReadingRepository.findById(savedReading.getId()).orElseThrow();
        assertThat(reloaded.getMeterId()).isEqualTo(savedMeter.getMeterId());
        assertThat(reloaded.getMeter()).isNotNull();
        assertThat(reloaded.getMeter().getMeterNumber()).isEqualTo("M-TEST-A1");
    }
}
