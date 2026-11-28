package com.example.demo.client;

import com.example.demo.dto.MeterDto;
import com.example.demo.dto.MeterReadingDto;
import com.example.demo.exception.ForbiddenException;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.exception.ServiceUnavailableException;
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
            public MeterDto getMeterById(Long id) {
                if (cause instanceof FeignException.NotFound) {
                    throw new ResourceNotFoundException("Meter not found with id: " + id);
                }
                if (cause instanceof FeignException.Forbidden) {
                    throw new ForbiddenException("Access denied to meter #" + id);
                }
                log.error("Circuit breaker fallback for METER-SERVICE getMeterById({}): {}", id, cause.getMessage());
                throw new ServiceUnavailableException("METER-SERVICE is currently unavailable. Please try again later.");
            }

            @Override
            public List<MeterDto> getAllMeters() {
                log.warn("Circuit breaker fallback for METER-SERVICE getAllMeters(): {}", cause.getMessage());
                return Collections.emptyList();
            }

            @Override
            public List<MeterDto> getMetersByUserId(Long userId) {
                log.warn("Circuit breaker fallback for METER-SERVICE getMetersByUserId({}): {}", userId, cause.getMessage());
                return Collections.emptyList();
            }

            @Override
            public List<MeterReadingDto> getReadingsForMeter(Long meterId) {
                log.warn("Circuit breaker fallback for METER-SERVICE getReadingsForMeter({}): {}", meterId, cause.getMessage());
                return Collections.emptyList();
            }
        };
    }
}
