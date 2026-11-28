package com.example.demo.repository;

import com.example.demo.model.Alert;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AlertRepository extends JpaRepository<Alert, Long> {
    List<Alert> findByMeterIdOrderByCreatedAtDesc(Long meterId);
    List<Alert> findByMeterIdInOrderByCreatedAtDesc(List<Long> meterIds);
    List<Alert> findByStatusOrderByCreatedAtDesc(String status);
    List<Alert> findByUsageIdOrderByCreatedAtDesc(Long usageId);
    Optional<Alert> findFirstByUsageIdAndTypeOrderByCreatedAtDesc(Long usageId, String type);
    boolean existsByUsageIdAndType(Long usageId, String type);
    List<Alert> findAllByOrderByCreatedAtDesc();

    @Query("SELECT COUNT(a) FROM Alert a WHERE UPPER(a.status) = UPPER(:status)")
    long countByStatus(@Param("status") String status);
}
