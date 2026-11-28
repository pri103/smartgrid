package com.example.demo.contract;

import com.example.demo.dto.MeterDto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.contract.stubrunner.spring.AutoConfigureStubRunner;
import org.springframework.cloud.contract.stubrunner.spring.StubRunnerPort;
import org.springframework.cloud.contract.stubrunner.spring.StubRunnerProperties;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@AutoConfigureStubRunner(
        ids = "com.example:MeterService:+:stubs",
        stubsMode = StubRunnerProperties.StubsMode.LOCAL
)
class UsageMeterContractConsumerTest {

    @StubRunnerPort("MeterService")
    private int meterStubPort;

    @Test
    @DisplayName("Consumer contract: UsageService reads MeterDto from MeterService stub for GET /meters/1")
    void consumerContract_getMeterById_matchesProviderStub() {
        RestClient client = RestClient.create("http://localhost:" + meterStubPort);

        MeterDto meter = client.get()
                .uri("/meters/1")
                .retrieve()
                .body(MeterDto.class);

        assertThat(meter).isNotNull();
        assertThat(meter.getMeterId()).isEqualTo(1L);
        assertThat(meter.getMeterNumber()).isEqualTo("M001");
        assertThat(meter.getOwner()).isEqualTo("Priya");
        assertThat(meter.getThreshold()).isEqualTo(50.0);
        assertThat(meter.getUserId()).isEqualTo(4L);
    }

    @Test
    @DisplayName("Consumer contract: UsageService receives 404 JSON from MeterService stub for missing meter /meters/999")
    void consumerContract_missingMeter_returns404() {
        RestClient client = RestClient.create("http://localhost:" + meterStubPort);

        assertThatThrownBy(() -> client.get()
                .uri("/meters/999")
                .retrieve()
                .toBodilessEntity())
                .isInstanceOf(HttpClientErrorException.NotFound.class)
                .satisfies(ex -> {
                    HttpClientErrorException.NotFound nf = (HttpClientErrorException.NotFound) ex;
                    assertThat(nf.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
                    assertThat(nf.getResponseBodyAsString()).contains("Meter not found with id: 999");
                });
    }
}
