package com.sentinelx.fraud;

import com.sentinelx.entity.FraudRule;
import java.util.Optional;

/** One detection strategy. Weights and thresholds come from the {@link FraudRule} row, not from code. */
public interface Detector {
    String code();

    /** Returns a human readable explanation when the rule fires. */
    Optional<String> detect(RuleContext context, FraudRule rule);
}
