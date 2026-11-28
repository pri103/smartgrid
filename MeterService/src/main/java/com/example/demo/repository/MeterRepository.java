package com.example.demo.repository;

import com.example.demo.model.Meter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MeterRepository extends JpaRepository<Meter, Long> {
    Optional<Meter> findByMeterNumber(String meterNumber);
    boolean existsByMeterNumber(String meterNumber);
    List<Meter> findByUserId(Long userId);
    List<Meter> findByUserIdOrderByMeterIdAsc(Long userId);
    boolean existsByMeterIdAndUserId(Long meterId, Long userId);
}
