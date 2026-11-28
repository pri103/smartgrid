package com.example.demo.repository;

import com.example.demo.model.UsageRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface UsageRepository extends JpaRepository<UsageRecord, Long> {
    List<UsageRecord> findByMeterIdOrderByTimestampDesc(Long meterId);
    List<UsageRecord> findByMeterIdInOrderByTimestampDesc(List<Long> meterIds);
    List<UsageRecord> findByMeterIdAndTimestampBetweenOrderByTimestampDesc(Long meterId, LocalDateTime start, LocalDateTime end);
    List<UsageRecord> findByMeterIdInAndTimestampBetweenOrderByTimestampDesc(List<Long> meterIds, LocalDateTime start, LocalDateTime end);
    List<UsageRecord> findAllByOrderByTimestampDesc();
    List<UsageRecord> findByTimestampAfterOrderByTimestampDesc(LocalDateTime cutoff);

    @Query("SELECT COALESCE(SUM(u.consumption), 0.0) FROM UsageRecord u WHERE u.meterId = :meterId")
    Double sumConsumptionByMeterId(@Param("meterId") Long meterId);

    @Query("SELECT COALESCE(AVG(u.consumption), 0.0) FROM UsageRecord u WHERE u.meterId = :meterId")
    Double avgConsumptionByMeterId(@Param("meterId") Long meterId);

    @Query("SELECT COALESCE(SUM(u.consumption), 0.0) FROM UsageRecord u WHERE u.meterId = :meterId AND u.timestamp BETWEEN :start AND :end")
    Double sumConsumptionByMeterIdAndTimestampBetween(@Param("meterId") Long meterId,
                                                      @Param("start") LocalDateTime start,
                                                      @Param("end") LocalDateTime end);

    @Query("SELECT COALESCE(AVG(u.consumption), 0.0) FROM UsageRecord u WHERE u.meterId = :meterId AND u.timestamp BETWEEN :start AND :end")
    Double avgConsumptionByMeterIdAndTimestampBetween(@Param("meterId") Long meterId,
                                                      @Param("start") LocalDateTime start,
                                                      @Param("end") LocalDateTime end);

    @Query("SELECT COALESCE(MAX(u.consumption), 0.0) FROM UsageRecord u WHERE u.meterId = :meterId AND u.timestamp BETWEEN :start AND :end")
    Double maxConsumptionByMeterIdAndTimestampBetween(@Param("meterId") Long meterId,
                                                      @Param("start") LocalDateTime start,
                                                      @Param("end") LocalDateTime end);

    @Query("SELECT COALESCE(MIN(u.consumption), 0.0) FROM UsageRecord u WHERE u.meterId = :meterId AND u.timestamp BETWEEN :start AND :end")
    Double minConsumptionByMeterIdAndTimestampBetween(@Param("meterId") Long meterId,
                                                      @Param("start") LocalDateTime start,
                                                      @Param("end") LocalDateTime end);
}
