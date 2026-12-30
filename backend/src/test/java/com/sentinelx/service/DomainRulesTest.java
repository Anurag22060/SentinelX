package com.sentinelx.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.sentinelx.entity.InvestigationStatus;
import com.sentinelx.entity.RiskLevel;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class DomainRulesTest {

    @ParameterizedTest
    @CsvSource({"0,LOW", "29,LOW", "30,MEDIUM", "59,MEDIUM", "60,HIGH", "79,HIGH", "80,CRITICAL", "100,CRITICAL"})
    void riskBandBoundaries(int score, RiskLevel level) {
        assertThat(RiskLevel.of(score)).isEqualTo(level);
    }

    @Test
    void investigationStateMachine() {
        assertThat(InvestigationStatus.OPEN.allowedNext()).containsExactly(InvestigationStatus.UNDER_INVESTIGATION);
        assertThat(InvestigationStatus.UNDER_INVESTIGATION.allowedNext())
                .containsExactlyInAnyOrder(InvestigationStatus.CONFIRMED_FRAUD, InvestigationStatus.FALSE_POSITIVE);
        assertThat(InvestigationStatus.CLOSED.allowedNext()).isEmpty();
    }
}
