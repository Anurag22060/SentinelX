package com.sentinelx.dto;

import com.sentinelx.entity.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class TransactionDtos {
    private TransactionDtos() {
    }

    public record CreateTransactionRequest(
            @NotBlank String accountNumber,
            @NotNull @DecimalMin("0.01") @DecimalMax("1000000000") @Digits(integer = 12, fraction = 2) BigDecimal amount,
            @NotBlank @Pattern(regexp = "USD|EUR|GBP|INR|SGD|AED", message = "unsupported currency") String currency,
            @NotNull TransactionType type,
            @NotBlank @Size(max = 100) String merchant,
            @NotBlank @Pattern(regexp = "[A-Z]{2}", message = "ISO 3166 two-letter code") String country,
            @Size(max = 80) String city,
            @NotBlank @Size(max = 80) String deviceId,
            @Size(max = 200) String deviceInfo) {
    }

    public record BatchRequest(@NotEmpty @Size(max = 20) List<@Valid CreateTransactionRequest> transactions) {
    }

    public record DecisionRequest(@Size(max = 500) String note) {
    }

    public record RuleHitResponse(String ruleCode, String ruleName, int score, String explanation) {
    }

    public record TransactionResponse(
            String reference, String accountNumber, String holderName, BigDecimal amount, String currency,
            TransactionType type, String merchant, String country, String city, String deviceId, String deviceInfo,
            Instant timestamp, TransactionStatus status, String failureReason, int riskScore, RiskLevel riskLevel,
            List<RuleHitResponse> ruleHits, String alertReference, String createdBy, String decidedBy,
            Instant decidedAt, String decisionNote) {
    }
}
