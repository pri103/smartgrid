package com.example.demo.client;

import com.example.demo.dto.AlertRequestDto;
import com.example.demo.dto.AlertResponseDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

@FeignClient(name = "ALERT-SERVICE", fallbackFactory = AlertClientFallbackFactory.class)
public interface AlertClient {

    @PostMapping("/alerts")
    AlertResponseDto createAlert(@RequestBody AlertRequestDto request);

    @GetMapping("/alerts")
    List<AlertResponseDto> getAllAlerts();

    @GetMapping("/alerts/status/{status}")
    List<AlertResponseDto> getAlertsByStatus(@PathVariable("status") String status);
}
