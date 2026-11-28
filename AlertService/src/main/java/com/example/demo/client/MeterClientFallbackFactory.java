package com.example.demo.client;

import com.example.demo.dto.MeterDto;
import com.example.demo.exception.ResourceNotFoundException;
import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

@Component
public class MeterClientFallbackFactory implements FallbackFactory<MeterClient> {

    private static final Logger log = LoggerFactory.getLogger(MeterClientFallbackFactory.class);

    @Override
    public MeterClient create(Throwable cause) {
        return new MeterClient() {
            @Override
            public List<MeterDto> getMetersByUserId(Long userId) {
                log.warn("Circuit breaker fallback for METER-SERVICE getMetersByUserId({}): {}", userId, cause.getMessage());
                return Collections.emptyList();
            }

            @Override
            public MeterDto getMeterById(Long id) {
                if (cause instanceof FeignException.NotFound) {
                    throw new ResourceNotFoundException("Meter not found with id: " + id);
                }
                log.warn("Circuit breaker fallback for METER-SERVICE getMeterById({}): {}", id, cause.getMessage());
                return null;
            }
        };
    }
}
