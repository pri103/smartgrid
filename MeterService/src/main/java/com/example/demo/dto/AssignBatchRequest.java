package com.example.demo.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.List;

public class AssignBatchRequest {

    @NotNull(message = "User ID is required")
    @Positive(message = "User ID must be positive")
    private Long userId;

    private String owner;

    @NotEmpty(message = "Meter IDs list cannot be empty")
    private List<Long> meterIds;

    public AssignBatchRequest() {
    }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getOwner() { return owner; }
    public void setOwner(String owner) { this.owner = owner; }
    public List<Long> getMeterIds() { return meterIds; }
    public void setMeterIds(List<Long> meterIds) { this.meterIds = meterIds; }
}
