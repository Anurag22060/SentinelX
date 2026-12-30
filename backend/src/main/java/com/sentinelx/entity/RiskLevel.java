package com.sentinelx.entity;

public enum RiskLevel {
    LOW, MEDIUM, HIGH, CRITICAL;

    /** 0-29 low, 30-59 medium, 60-79 high, 80-100 critical. */
    public static RiskLevel of(int score) {
        if (score >= 80) return CRITICAL;
        if (score >= 60) return HIGH;
        if (score >= 30) return MEDIUM;
        return LOW;
    }
}
