package com.example.demo.client;

import com.example.demo.dto.MeterDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

@FeignClient(name = "METER-SERVICE", fallbackFactory = MeterClientFallbackFactory.class)
public interface MeterClient {

    @GetMapping("/meters/user/{userId}")
    List<MeterDto> getMetersByUserId(@PathVariable("userId") Long userId);

    @GetMapping("/meters/{id}")
    MeterDto getMeterById(@PathVariable("id") Long id);
}
