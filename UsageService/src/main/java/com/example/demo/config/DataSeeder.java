package com.example.demo.config;

import com.example.demo.model.UsageRecord;
import com.example.demo.repository.UsageRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.LocalDateTime;

@Configuration
public class DataSeeder {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    @Bean
    public ApplicationRunner seedUsageRecords(UsageRepository usageRepository) {
        return args -> {
            if (usageRepository.count() == 0) {
                LocalDateTime now = LocalDateTime.now();
                usageRepository.save(new UsageRecord(1L, now.minusDays(2), 31.5, 229.4));
                usageRepository.save(new UsageRecord(1L, now.minusHours(10), 42.0, 231.1));
                usageRepository.save(new UsageRecord(1L, now.minusHours(3), 47.8, 228.6));
                usageRepository.save(new UsageRecord(2L, now.minusDays(1), 29.4, 232.0));
                usageRepository.save(new UsageRecord(3L, now.minusHours(5), 55.2, 226.8));
                log.info("Seeded 5 demo usage records in usage_records table");
            }
        };
    }
}
