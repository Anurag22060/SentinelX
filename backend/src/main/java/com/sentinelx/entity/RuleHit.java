package com.sentinelx.entity;

import jakarta.persistence.Embeddable;

@Embeddable
public record RuleHit(String ruleCode, String ruleName, int score, String explanation) {
}
