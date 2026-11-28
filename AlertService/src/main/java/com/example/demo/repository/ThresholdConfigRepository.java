package com.example.demo.repository;

import com.example.demo.model.ThresholdConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ThresholdConfigRepository extends JpaRepository<ThresholdConfig, Long> {
    Optional<ThresholdConfig> findByMeterId(Long meterId);
    boolean existsByMeterId(Long meterId);
}
