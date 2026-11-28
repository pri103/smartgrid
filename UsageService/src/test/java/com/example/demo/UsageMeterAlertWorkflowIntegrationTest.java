package com.example.demo;

import com.example.demo.client.AlertClient;
import com.example.demo.client.MeterClient;
import com.example.demo.dto.AlertRequestDto;
import com.example.demo.dto.AlertResponseDto;
import com.example.demo.dto.MeterDto;
import com.example.demo.model.UsageRecord;
import com.example.demo.repository.UsageRepository;
import feign.FeignException;
import feign.Request;
import feign.RequestTemplate;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class UsageMeterAlertWorkflowIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UsageRepository usageRepository;

    @MockitoBean
    private MeterClient meterClient;

    @MockitoBean
    private AlertClient alertClient;

    @Value("${jwt.secret}")
    private String jwtSecret;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    private String generateToken(Long userId, String username, String role) {
        return Jwts.builder()
                .subject(username)
                .claim("username", username)
                .claim("userId", userId)
                .claim("role", role)
                .claim("tokenType", "access")
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 300_000))
                .signWith(Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8)))
                .compact();
    }

    @Test
    @DisplayName("@SpringBootTest E2E Usage -> Meter -> Alert workflow: persists to PostgreSQL and triggers AlertClient")
    void endToEndUsageToMeterToAlertWorkflow() throws Exception {
        String userToken = generateToken(14L, "priya", "USER");
        MeterDto meter1 = new MeterDto(1L, "M001", "HQ Substation Alpha", "Priya", "ACTIVE", 40.0, 14L);
        when(meterClient.getMeterById(1L)).thenReturn(meter1);
        when(alertClient.createAlert(any())).thenReturn(
                new AlertResponseDto(901L, 1L, 40.0, 85.0, "Critical Overload", "OPEN", LocalDateTime.now())
        );

        long countBefore = usageRepository.count();

        mockMvc.perform(post("/usage")
                        .header("Authorization", "Bearer " + userToken)
                        .header("X-User-Id", "14")
                        .header("X-User-Role", "USER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"meterId\":1,\"kwh\":85.0,\"voltage\":182.0}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.meterId").value(1))
                .andExpect(jsonPath("$.consumption").value(85.0))
                .andExpect(jsonPath("$.kwh").value(85.0))
                .andExpect(jsonPath("$.anomalyDetected").value(true));

        assertThat(usageRepository.count()).isEqualTo(countBefore + 1);
        ArgumentCaptor<AlertRequestDto> captor = ArgumentCaptor.forClass(AlertRequestDto.class);
        verify(alertClient, atLeast(2)).createAlert(captor.capture());
        assertThat(captor.getAllValues()).extracting(AlertRequestDto::getType)
                .contains("OVERLOAD", "LOW_VOLTAGE");

        // Forecast endpoint backed by real repository + mocked MeterClient
        mockMvc.perform(get("/usage/1/forecast")
                        .header("Authorization", "Bearer " + userToken)
                        .header("X-User-Id", "14")
                        .header("X-User-Role", "USER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.meterId").value(1))
                .andExpect(jsonPath("$.predictedConsumption").exists());
    }

    @Test
    @DisplayName("@SpringBootTest negative cases: missing meter 404, non-owner USER 403, invalid token 401, invalid input 400")
    void negativeWorkflowCases() throws Exception {
        String otherUserToken = generateToken(99L, "other_user", "USER");
        MeterDto meter1 = new MeterDto(1L, "M001", "HQ Substation Alpha", "Priya", "ACTIVE", 40.0, 14L);
        when(meterClient.getMeterById(1L)).thenReturn(meter1);

        Request req999 = Request.create(Request.HttpMethod.GET, "/meters/999", Collections.emptyMap(), null, new RequestTemplate());
        when(meterClient.getMeterById(999L)).thenThrow(new FeignException.NotFound("Not found", req999, null, null));

        // 401 invalid token
        mockMvc.perform(post("/usage")
                        .header("Authorization", "Bearer invalid.jwt")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"meterId\":1,\"consumption\":20.0}"))
                .andExpect(status().isUnauthorized());

        // 403 non-owner USER
        mockMvc.perform(post("/usage")
                        .header("Authorization", "Bearer " + otherUserToken)
                        .header("X-User-Id", "99")
                        .header("X-User-Role", "USER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"meterId\":1,\"consumption\":20.0}"))
                .andExpect(status().isForbidden());

        // 404 missing meter
        mockMvc.perform(post("/usage")
                        .header("Authorization", "Bearer " + otherUserToken)
                        .header("X-User-Id", "99")
                        .header("X-User-Role", "USER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"meterId\":999,\"consumption\":20.0}"))
                .andExpect(status().isNotFound());

        // 400 invalid input
        mockMvc.perform(post("/usage")
                        .header("Authorization", "Bearer " + otherUserToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"meterId\":1,\"consumption\":-10.0}"))
                .andExpect(status().isBadRequest());
    }
}
