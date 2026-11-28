package com.example.demo.client;

import com.example.demo.dto.AlertDto;
import com.example.demo.dto.AlertRequestDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "ALERT-SERVICE", fallbackFactory = AlertClientFallbackFactory.class)
public interface AlertClient {

    @PostMapping("/alerts")
    AlertDto createAlert(@RequestBody AlertRequestDto request);
}
