package com.sentinelx.fraud;

import com.sentinelx.entity.TransactionType;
import java.math.BigDecimal;

/** Immutable snapshot of everything a rule may look at. Counts exclude the transaction being scored. */
public record RuleContext(
        BigDecimal amount,
        TransactionType type,
        String currency,
        String country,
        String homeCountry,
        String deviceId,
        BigDecimal singleTxnLimit,
        BigDecimal dailyLimit,
        History history) {

    /** Lazily evaluated account history, so disabled rules cost no queries. */
    public interface History {
        long attemptsWithinSeconds(int seconds);
        long failuresWithinSeconds(int seconds);
        BigDecimal debitTotalWithinSeconds(int seconds);
        /** Amounts of the most recent approved transactions. */
        java.util.List<BigDecimal> recentApprovedAmounts();
        boolean hasApprovedInCountry(String country);
        boolean isSuspiciousDevice(String deviceId);
    }
}
