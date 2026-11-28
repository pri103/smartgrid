package com.example.demo.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public class ThresholdConfigRequest {

    @NotNull(message = "Max consumption threshold cannot be null")
    @Positive(message = "Max consumption threshold must be greater than zero")
    private Double maxConsumptionKwh;

    public ThresholdConfigRequest() {
    }

    public ThresholdConfigRequest(Double maxConsumptionKwh) {
        this.maxConsumptionKwh = maxConsumptionKwh;
    }

    public Double getMaxConsumptionKwh() { return maxConsumptionKwh; }
    public void setMaxConsumptionKwh(Double maxConsumptionKwh) { this.maxConsumptionKwh = maxConsumptionKwh; }
}
