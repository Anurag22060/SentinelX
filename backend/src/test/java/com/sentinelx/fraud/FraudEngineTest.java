package com.sentinelx.fraud;

import static org.assertj.core.api.Assertions.assertThat;

import com.sentinelx.entity.FraudRule;
import com.sentinelx.entity.RuleHit;
import com.sentinelx.entity.TransactionType;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class FraudEngineTest {

    private final FraudEngine engine = new FraudEngine(List.of(Detectors.highAmount(), Detectors.velocityWindow(),
            Detectors.rapidFire(), Detectors.unusualLocation(), Detectors.repeatedFailures(),
            Detectors.unusualActivity(), Detectors.suspiciousDevice(), Detectors.limitBreach()));

    private static FraudRule rule(String code, int weight, String threshold, Integer window) {
        FraudRule r = new FraudRule();
        r.setCode(code);
        r.setName(code);
        r.setEnabled(true);
        r.setWeight(weight);
        r.setThreshold(threshold == null ? null : new BigDecimal(threshold));
        r.setWindowSeconds(window);
        return r;
    }

    /** Configurable history stub. */
    private static final class Stub implements RuleContext.History {
        long attempts;
        long failures;
        BigDecimal debitTotal = BigDecimal.ZERO;
        List<BigDecimal> recent = List.of();
        boolean knownCountry;
        boolean badDevice;

        public long attemptsWithinSeconds(int s) { return attempts; }
        public long failuresWithinSeconds(int s) { return failures; }
        public BigDecimal debitTotalWithinSeconds(int s) { return debitTotal; }
        public List<BigDecimal> recentApprovedAmounts() { return recent; }
        public boolean hasApprovedInCountry(String c) { return knownCountry; }
        public boolean isSuspiciousDevice(String d) { return badDevice; }
    }

    private static RuleContext context(String amount, String country, Stub history) {
        return new RuleContext(new BigDecimal(amount), TransactionType.PAYMENT, "USD", country, "US", "dev-1",
                new BigDecimal("50000"), new BigDecimal("100000"), history);
    }

    private List<String> codes(RuleContext c, FraudRule... rules) {
        return engine.evaluate(c, List.of(rules)).hits().stream().map(RuleHit::ruleCode).toList();
    }

    @ParameterizedTest
    @CsvSource({"9999.99,false", "10000.00,true", "10000.01,true"})
    void highAmountBoundary(String amount, boolean fires) {
        assertThat(codes(context(amount, "US", new Stub()), rule("HIGH_AMOUNT", 60, "10000", null)))
                .hasSize(fires ? 1 : 0);
    }

    @ParameterizedTest
    @CsvSource({"3,false", "4,true"})
    void velocityCountsTheCurrentTransaction(long prior, boolean fires) {
        Stub h = new Stub();
        h.attempts = prior;
        assertThat(codes(context("10", "US", h), rule("VELOCITY_WINDOW", 35, "4", 600))).hasSize(fires ? 1 : 0);
    }

    @Test
    void rapidFireAndRepeatedFailures() {
        Stub h = new Stub();
        h.attempts = 2;
        h.failures = 3;
        assertThat(codes(context("10", "US", h), rule("RAPID_FIRE", 30, "2", 60),
                rule("REPEATED_FAILURES", 30, "3", 1800))).containsExactly("RAPID_FIRE", "REPEATED_FAILURES");
    }

    @Test
    void unusualLocationIgnoresHomeAndKnownCountries() {
        Stub h = new Stub();
        FraudRule r = rule("UNUSUAL_LOCATION", 25, null, null);
        assertThat(codes(context("10", "US", h), r)).isEmpty();
        assertThat(codes(context("10", "BR", h), r)).hasSize(1);
        h.knownCountry = true;
        assertThat(codes(context("10", "BR", h), r)).isEmpty();
    }

    @Test
    void unusualActivityNeedsThreeSamples() {
        Stub h = new Stub();
        FraudRule r = rule("UNUSUAL_ACTIVITY", 30, "5", null);
        h.recent = List.of(BigDecimal.TEN, BigDecimal.TEN);
        assertThat(codes(context("500", "US", h), r)).isEmpty();
        h.recent = List.of(BigDecimal.TEN, BigDecimal.TEN, BigDecimal.TEN);
        assertThat(codes(context("50", "US", h), r)).isEmpty();
        assertThat(codes(context("50.01", "US", h), r)).hasSize(1);
    }

    @Test
    void limitBreachCoversSingleAndDailyLimits() {
        Stub h = new Stub();
        FraudRule r = rule("LIMIT_BREACH", 30, null, 86400);
        assertThat(codes(context("50000.01", "US", h), r)).hasSize(1);
        assertThat(codes(context("100", "US", h), r)).isEmpty();
        h.debitTotal = new BigDecimal("99950");
        assertThat(codes(context("100", "US", h), r)).hasSize(1);
    }

    @Test
    void scoreIsCappedAt100AndEveryHitIsExplained() {
        Stub h = new Stub();
        h.badDevice = true;
        FraudEngine.Evaluation result = engine.evaluate(context("20000", "US", h),
                List.of(rule("HIGH_AMOUNT", 80, "10000", null), rule("SUSPICIOUS_DEVICE", 80, null, null)));
        assertThat(result.score()).isEqualTo(100);
        assertThat(result.hits()).hasSize(2).allSatisfy(hit -> assertThat(hit.explanation()).isNotBlank());
    }

    @Test
    void disabledRulesNeverFire() {
        FraudRule r = rule("HIGH_AMOUNT", 60, "1", null);
        r.setEnabled(false);
        assertThat(engine.evaluate(context("100", "US", new Stub()), List.of(r)).score()).isZero();
    }
}
