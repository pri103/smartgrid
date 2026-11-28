package com.example.demo.config;

import com.example.demo.model.Meter;
import com.example.demo.model.MeterReading;
import com.example.demo.repository.MeterReadingRepository;
import com.example.demo.repository.MeterRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Configuration
public class DataSeeder {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    @Bean
    public ApplicationRunner seedMetersAndReadings(MeterRepository meterRepository,
                                                    MeterReadingRepository meterReadingRepository) {
        return args -> {
            if (meterRepository.count() == 0) {
                Meter m1 = new Meter("M001", "Substation Alpha - Sector 1", "Priya", "ACTIVE", 50.0, 4L);
                Meter m2 = new Meter("M002", "Substation Beta - Sector 2", "Priya", "ACTIVE", 45.0, 4L);
                Meter m3 = new Meter("M003", "Industrial Feeder Gamma", "Rahul", "ACTIVE", 60.0, 5L);
                Meter m4 = new Meter("M004", "Commercial Zone Delta", "student_user", "ACTIVE", 55.0, 3L);
                m1.setInstalledDate(LocalDate.now().minusYears(2));
                m2.setInstalledDate(LocalDate.now().minusMonths(18));
                m3.setInstalledDate(LocalDate.now().minusYears(1));
                m4.setInstalledDate(LocalDate.now().minusMonths(8));
                m1 = meterRepository.save(m1);
                m2 = meterRepository.save(m2);
                m3 = meterRepository.save(m3);
                m4 = meterRepository.save(m4);

                LocalDateTime now = LocalDateTime.now();
                meterReadingRepository.save(new MeterReading(m1.getMeterId(), now.minusHours(12), 28.4));
                meterReadingRepository.save(new MeterReading(m1.getMeterId(), now.minusHours(4), 41.2));
                meterReadingRepository.save(new MeterReading(m2.getMeterId(), now.minusHours(8), 33.8));
                meterReadingRepository.save(new MeterReading(m3.getMeterId(), now.minusHours(6), 54.0));
                meterReadingRepository.save(new MeterReading(m4.getMeterId(), now.minusHours(2), 39.5));

                log.info("Seeded 4 demo smart meters and initial readings");
            }
        };
    }
}
