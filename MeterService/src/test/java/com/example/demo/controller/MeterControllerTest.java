package com.example.demo.controller;

import com.example.demo.dto.MeterDto;
import com.example.demo.dto.MeterReadingDto;
import com.example.demo.dto.MeterReadingRequest;
import com.example.demo.dto.MeterRequest;
import com.example.demo.exception.ConflictException;
import com.example.demo.exception.GlobalExceptionHandler;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.service.MeterService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class MeterControllerTest {

    private MockMvc mockMvc;

    @Mock
    private MeterService meterService;

    @InjectMocks
    private MeterController meterController;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(meterController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("GET /meters returns list of meter DTOs with 200 OK")
    void getAllMeters_returnsList() throws Exception {
        MeterDto m1 = new MeterDto(1L, "M001", "Substation Alpha", "GridPulse", "ACTIVE", 50.0, null);
        MeterDto m2 = new MeterDto(2L, "M002", "Substation Beta", "Apex", "ACTIVE", 40.0, null);

        when(meterService.getAllMeters(null, null)).thenReturn(List.of(m1, m2));

        mockMvc.perform(get("/meters"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].meterNumber", is("M001")))
                .andExpect(jsonPath("$[1].meterNumber", is("M002")));
    }

    @Test
    @DisplayName("GET /meters/{id} returns meter DTO with 200 OK when id exists")
    void getMeterById_success() throws Exception {
        MeterDto m1 = new MeterDto(1L, "M001", "Substation Alpha", "GridPulse", "ACTIVE", 50.0, null);

        when(meterService.getMeterById(1L, null, null)).thenReturn(m1);

        mockMvc.perform(get("/meters/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.meterId", is(1)))
                .andExpect(jsonPath("$.meterNumber", is("M001")))
                .andExpect(jsonPath("$.threshold", is(50.0)));
    }

    @Test
    @DisplayName("GET /meters/{id} returns standardized 404 NOT_FOUND when meter id does not exist")
    void getMeterById_notFound_returns404() throws Exception {
        when(meterService.getMeterById(999L, null, null))
                .thenThrow(new ResourceNotFoundException("Meter not found with id: 999"));

        mockMvc.perform(get("/meters/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)))
                .andExpect(jsonPath("$.message", containsString("Meter not found with id: 999")))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    @DisplayName("POST /meters registers new meter and returns 201 CREATED")
    void registerMeter_success() throws Exception {
        MeterRequest req = new MeterRequest("M003", "Substation Gamma", "Owner", "ACTIVE", 55.0);
        MeterDto created = new MeterDto(3L, "M003", "Substation Gamma", "Owner", "ACTIVE", 55.0, null);

        when(meterService.registerMeter(any(MeterRequest.class))).thenReturn(created);

        mockMvc.perform(post("/meters")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.meterId", is(3)))
                .andExpect(jsonPath("$.meterNumber", is("M003")))
                .andExpect(jsonPath("$.threshold", is(55.0)));
    }

    @Test
    @DisplayName("POST /meters returns 409 CONFLICT on duplicate meter number")
    void registerMeter_duplicate_returns409() throws Exception {
        MeterRequest req = new MeterRequest("M001", "Substation Alpha", "Owner", "ACTIVE", 50.0);
        when(meterService.registerMeter(any(MeterRequest.class)))
                .thenThrow(new ConflictException("Meter with number M001 already exists"));

        mockMvc.perform(post("/meters")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status", is(409)))
                .andExpect(jsonPath("$.message", containsString("already exists")));
    }

    @Test
    @DisplayName("DELETE /meters/{id} returns 204 NO_CONTENT")
    void deleteMeter_returns204() throws Exception {
        doNothing().when(meterService).deleteMeter(1L);

        mockMvc.perform(delete("/meters/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("POST /meters/{meterId}/readings returns 404 when target meter is invalid")
    void addReading_invalidMeterId_returns404() throws Exception {
        when(meterService.recordReading(eq(999L), any(MeterReadingRequest.class)))
                .thenThrow(new ResourceNotFoundException("Meter not found with id: 999"));

        mockMvc.perform(post("/meters/999/readings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"consumption\": 25.0}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)))
                .andExpect(jsonPath("$.message", containsString("Meter not found with id: 999")));
    }

    @Test
    @DisplayName("POST /meters accepts meterCode and customerName aliases and returns compatible fields")
    void registerMeter_acceptsBackwardCompatibleAliases() throws Exception {
        MeterDto created = new MeterDto(10L, "M900", "Substation Z", "Grid Customer", "ACTIVE", 55.0, null);
        when(meterService.registerMeter(any(MeterRequest.class))).thenReturn(created);

        mockMvc.perform(post("/meters")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"meterCode\":\"M900\",\"location\":\"Substation Z\",\"customerName\":\"Grid Customer\",\"threshold\":55.0}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", is(10)))
                .andExpect(jsonPath("$.meterId", is(10)))
                .andExpect(jsonPath("$.meterNumber", is("M900")))
                .andExpect(jsonPath("$.meterCode", is("M900")))
                .andExpect(jsonPath("$.owner", is("Grid Customer")))
                .andExpect(jsonPath("$.customerName", is("Grid Customer")));
    }

    @Test
    @DisplayName("POST /meters returns standardized 400 JSON on malformed JSON payload")
    void registerMeter_malformedJson_returnsStandard400() throws Exception {
        mockMvc.perform(post("/meters")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.error", is("Bad Request")))
                .andExpect(jsonPath("$.message").exists())
                .andExpect(jsonPath("$.path", is("/meters")));
    }
}
