package com.sentinelx.dto;

import com.sentinelx.entity.AccountStatus;
import com.sentinelx.entity.RiskLevel;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;

public final class AccountDtos {
    private AccountDtos() {
    }

    public record CreateAccountRequest(
            @NotBlank @Size(max = 100) String holderName,
            @NotBlank @Pattern(regexp = "USD|EUR|GBP|INR|SGD|AED", message = "unsupported currency") String currency,
            @NotNull @DecimalMin("0.00") @Digits(integer = 12, fraction = 2) BigDecimal openingBalance,
            @DecimalMin("1.00") @Digits(integer = 12, fraction = 2) BigDecimal singleTxnLimit,
            @DecimalMin("1.00") @Digits(integer = 12, fraction = 2) BigDecimal dailyLimit,
            @NotBlank @Pattern(regexp = "[A-Z]{2}", message = "ISO 3166 two-letter code") String homeCountry) {
    }

    public record UpdateAccountRequest(
            @NotBlank @Size(max = 100) String holderName,
            @NotNull @DecimalMin("1.00") @Digits(integer = 12, fraction = 2) BigDecimal singleTxnLimit,
            @NotNull @DecimalMin("1.00") @Digits(integer = 12, fraction = 2) BigDecimal dailyLimit,
            @NotBlank @Pattern(regexp = "[A-Z]{2}", message = "ISO 3166 two-letter code") String homeCountry) {
    }

    public record StatusChangeRequest(@NotBlank @Size(max = 255) String reason) {
    }

    public record AccountResponse(
            String accountNumber, String holderName, String currency, BigDecimal balance, BigDecimal heldAmount,
            BigDecimal availableBalance, BigDecimal singleTxnLimit, BigDecimal dailyLimit, String homeCountry,
            AccountStatus status, String statusReason, int riskScore, RiskLevel riskLevel, Instant createdAt) {
    }
}
