package com.example.demo.repository;

import com.example.demo.model.MeterReading;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface MeterReadingRepository extends JpaRepository<MeterReading, Long> {
    List<MeterReading> findByMeterIdOrderByTimestampDesc(Long meterId);
    List<MeterReading> findByMeterId(Long meterId);
    List<MeterReading> findByMeterIdAndTimestampBetweenOrderByTimestampDesc(Long meterId, LocalDateTime start, LocalDateTime end);
    List<MeterReading> findAllByOrderByTimestampDesc();

    @Query("SELECT COALESCE(SUM(r.consumption), 0.0) FROM MeterReading r WHERE r.meterId = :meterId")
    Double sumConsumptionByMeterId(@Param("meterId") Long meterId);

    @Query("SELECT COALESCE(AVG(r.consumption), 0.0) FROM MeterReading r WHERE r.meterId = :meterId")
    Double avgConsumptionByMeterId(@Param("meterId") Long meterId);
}
