package com.sentinelx.dto;

import com.sentinelx.entity.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;

public final class FraudDtos {
    private FraudDtos() {
    }

    public record RuleResponse(String code, String name, String description, boolean enabled, int weight,
                               BigDecimal threshold, Integer windowSeconds) {
    }

    public record UpdateRuleRequest(
            @NotNull Boolean enabled,
            @NotNull @Min(1) @Max(100) Integer weight,
            @DecimalMin("1") BigDecimal threshold,
            @Min(1) @Max(604800) Integer windowSeconds) {
    }

    public record SettingsDto(@NotNull @Min(1) @Max(100) Integer flagThreshold,
                              @NotNull @Min(1) @Max(100) Integer blockThreshold) {
    }

    public record DeviceRequest(@NotBlank @Size(max = 80) String deviceId, @NotBlank @Size(max = 255) String reason) {
    }

    public record DeviceResponse(String deviceId, String reason, String addedBy, Instant createdAt) {
    }

    public record AlertResponse(
            String reference, String transactionReference, String accountNumber, String holderName,
            BigDecimal amount, String currency, int riskScore, RiskLevel riskLevel, AlertStatus status,
            String summary, TransactionStatus transactionStatus, String investigationReference, Instant createdAt) {
    }
}
