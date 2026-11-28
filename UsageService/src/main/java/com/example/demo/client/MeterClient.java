package com.example.demo.client;

import com.example.demo.dto.MeterDto;
import com.example.demo.dto.MeterReadingDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

@FeignClient(name = "METER-SERVICE", fallbackFactory = MeterClientFallbackFactory.class)
public interface MeterClient {

    @GetMapping("/meters/{id}")
    MeterDto getMeterById(@PathVariable("id") Long id);

    @GetMapping("/meters")
    List<MeterDto> getAllMeters();

    @GetMapping("/meters/user/{userId}")
    List<MeterDto> getMetersByUserId(@PathVariable("userId") Long userId);

    @GetMapping("/meters/{meterId}/readings")
    List<MeterReadingDto> getReadingsForMeter(@PathVariable("meterId") Long meterId);
}
