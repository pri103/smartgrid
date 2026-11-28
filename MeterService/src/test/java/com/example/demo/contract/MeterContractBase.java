package com.example.demo.contract;

import com.example.demo.controller.MeterController;
import com.example.demo.dto.MeterDto;
import com.example.demo.exception.GlobalExceptionHandler;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.service.MeterService;
import io.restassured.module.mockmvc.RestAssuredMockMvc;
import org.junit.jupiter.api.BeforeEach;
import org.mockito.Mockito;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;

import static org.mockito.Mockito.when;

public abstract class MeterContractBase {

    @BeforeEach
    void setup() {
        MeterService meterService = Mockito.mock(MeterService.class);

        MeterDto meter1 = new MeterDto(
                1L, "M001", "Substation Alpha - Sector 1", "Priya",
                "ACTIVE", 50.0, 4L, LocalDate.of(2025, 1, 1)
        );
        when(meterService.getMeterById(1L, null, null)).thenReturn(meter1);
        when(meterService.getMeterById(999L, null, null))
                .thenThrow(new ResourceNotFoundException("Meter not found with id: 999"));

        MeterController controller = new MeterController(meterService);
        RestAssuredMockMvc.standaloneSetup(
                MockMvcBuilders.standaloneSetup(controller)
                        .setControllerAdvice(new GlobalExceptionHandler())
        );
    }
}
