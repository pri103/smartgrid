package com.example.demo.config;

import com.example.demo.model.Alert;
import com.example.demo.model.ThresholdConfig;
import com.example.demo.repository.AlertRepository;
import com.example.demo.repository.ThresholdConfigRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DataSeeder {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    @Bean
    public ApplicationRunner seedAlertsAndThresholds(AlertRepository alertRepository,
                                                     ThresholdConfigRepository thresholdConfigRepository) {
        return args -> {
            if (thresholdConfigRepository.count() == 0) {
                thresholdConfigRepository.save(new ThresholdConfig(1L, 50.0, "SYSTEM_SEED"));
                thresholdConfigRepository.save(new ThresholdConfig(2L, 45.0, "SYSTEM_SEED"));
                thresholdConfigRepository.save(new ThresholdConfig(3L, 60.0, "SYSTEM_SEED"));
                thresholdConfigRepository.save(new ThresholdConfig(4L, 55.0, "SYSTEM_SEED"));
                log.info("Seeded default threshold configs for meters 1-4");
            }
            if (alertRepository.count() == 0) {
                alertRepository.save(new Alert(1L, 50.0, 62.5,
                        "Critical Overload: Meter M001 exceeded threshold 50.00 kWh with consumption 62.50 kWh!", "OPEN"));
                alertRepository.save(new Alert(3L, 60.0, 74.0,
                        "Peak Demand Warning: Meter M003 exceeded threshold 60.00 kWh with consumption 74.00 kWh!", "ACKNOWLEDGED"));
                log.info("Seeded 2 demo anomaly alerts");
            }
        };
    }
}
