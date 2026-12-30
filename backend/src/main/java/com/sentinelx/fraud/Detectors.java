package com.sentinelx.fraud;

import com.sentinelx.entity.FraudRule;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;
import java.util.function.BiFunction;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class Detectors {

    private static Detector of(String code, BiFunction<RuleContext, FraudRule, Optional<String>> logic) {
        return new Detector() {
            public String code() {
                return code;
            }

            public Optional<String> detect(RuleContext context, FraudRule rule) {
                return logic.apply(context, rule);
            }
        };
    }

    private static Optional<String> when(boolean fired, String explanation, Object... args) {
        return fired ? Optional.of(explanation.formatted(args)) : Optional.empty();
    }

    @Bean
    public static Detector highAmount() {
        return of("HIGH_AMOUNT", (c, r) -> when(c.amount().compareTo(r.getThreshold()) >= 0,
                "Amount %s %s is at or above the %s threshold",
                c.currency(), c.amount().toPlainString(), r.getThreshold().toPlainString()));
    }

    @Bean
    public static Detector velocityWindow() {
        return of("VELOCITY_WINDOW", (c, r) -> {
            long count = c.history().attemptsWithinSeconds(r.getWindowSeconds()) + 1;
            return when(count > r.getThreshold().intValue(),
                    "%d transactions within %d minutes (limit %d)",
                    count, r.getWindowSeconds() / 60, r.getThreshold().intValue());
        });
    }

    @Bean
    public static Detector rapidFire() {
        return of("RAPID_FIRE", (c, r) -> {
            long prior = c.history().attemptsWithinSeconds(r.getWindowSeconds());
            return when(prior >= r.getThreshold().intValue(),
                    "%d earlier transactions in the last %d seconds", prior, r.getWindowSeconds());
        });
    }

    @Bean
    public static Detector unusualLocation() {
        return of("UNUSUAL_LOCATION", (c, r) -> when(
                !c.country().equals(c.homeCountry()) && !c.history().hasApprovedInCountry(c.country()),
                "Location %s differs from home country %s and was never used before", c.country(), c.homeCountry()));
    }

    @Bean
    public static Detector repeatedFailures() {
        return of("REPEATED_FAILURES", (c, r) -> {
            long failures = c.history().failuresWithinSeconds(r.getWindowSeconds());
            return when(failures >= r.getThreshold().intValue(),
                    "%d failed attempts in the last %d minutes", failures, r.getWindowSeconds() / 60);
        });
    }

    @Bean
    public static Detector unusualActivity() {
        return of("UNUSUAL_ACTIVITY", (c, r) -> {
            var recent = c.history().recentApprovedAmounts();
            if (recent.size() < 3) return Optional.empty();
            BigDecimal average = recent.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                    .divide(BigDecimal.valueOf(recent.size()), 2, RoundingMode.HALF_UP);
            return when(c.amount().compareTo(average.multiply(r.getThreshold())) > 0,
                    "Amount is more than %sx the recent average of %s",
                    r.getThreshold().stripTrailingZeros().toPlainString(), average.toPlainString());
        });
    }

    @Bean
    public static Detector suspiciousDevice() {
        return of("SUSPICIOUS_DEVICE", (c, r) -> when(c.history().isSuspiciousDevice(c.deviceId()),
                "Device %s is on the suspicious device list", c.deviceId()));
    }

    @Bean
    public static Detector limitBreach() {
        return of("LIMIT_BREACH", (c, r) -> {
            if (!c.type().isDebit()) return Optional.empty();
            if (c.amount().compareTo(c.singleTxnLimit()) > 0) {
                return Optional.of("Amount exceeds the single transaction limit of " + c.singleTxnLimit().toPlainString());
            }
            BigDecimal total = c.history().debitTotalWithinSeconds(r.getWindowSeconds()).add(c.amount());
            return when(total.compareTo(c.dailyLimit()) > 0,
                    "24h debit total %s exceeds the daily limit of %s",
                    total.toPlainString(), c.dailyLimit().toPlainString());
        });
    }
}
