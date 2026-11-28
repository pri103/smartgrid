package com.example.demo.repository;

import com.example.demo.dto.MeterReadingDto;
import com.example.demo.dto.UsageRequest;
import com.example.demo.model.UsageRecord;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class UsageDataModelIntegrationTest {

    @Autowired
    private UsageRepository usageRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("UsageRecord persists with meter_id reference and voltage/timestamp defaults")
    void usageRecord_persistsWithMeterIdAndDefaults() {
        UsageRecord record = new UsageRecord();
        record.setMeterId(1L);
        record.setConsumption(38.4);

        UsageRecord saved = usageRepository.saveAndFlush(record);

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getMeterId()).isEqualTo(1L);
        assertThat(saved.getVoltage()).isEqualTo(230.0);
        assertThat(saved.getTimestamp()).isNotNull();

        List<UsageRecord> records = usageRepository.findByMeterIdOrderByTimestampDesc(1L);
        assertThat(records).extracting(UsageRecord::getId).contains(saved.getId());
    }

    @Test
    @DisplayName("UsageRequest and MeterReadingDto support kwh alias while preserving consumption")
    void usageDtos_supportKwhAndConsumptionCompatibility() throws Exception {
        UsageRequest req = objectMapper.readValue("{\"meterId\":1,\"kwh\":44.5,\"voltage\":225.0}", UsageRequest.class);
        assertThat(req.getConsumption()).isEqualTo(44.5);
        assertThat(req.getVoltage()).isEqualTo(225.0);

        MeterReadingDto dto = new MeterReadingDto(99L, 1L, LocalDateTime.now(), 44.5, 225.0);
        String json = objectMapper.writeValueAsString(dto);
        assertThat(json).contains("\"consumption\":44.5");
        assertThat(json).contains("\"kwh\":44.5");
    }
}
