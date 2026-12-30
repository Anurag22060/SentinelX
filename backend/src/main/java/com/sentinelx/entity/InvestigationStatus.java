package com.sentinelx.entity;

import java.util.Set;

public enum InvestigationStatus {
    OPEN, UNDER_INVESTIGATION, CONFIRMED_FRAUD, FALSE_POSITIVE, CLOSED;

    public Set<InvestigationStatus> allowedNext() {
        return switch (this) {
            case OPEN -> Set.of(UNDER_INVESTIGATION);
            case UNDER_INVESTIGATION -> Set.of(CONFIRMED_FRAUD, FALSE_POSITIVE);
            case CONFIRMED_FRAUD, FALSE_POSITIVE -> Set.of(CLOSED);
            case CLOSED -> Set.of();
        };
    }

    public boolean isDecision() {
        return this == CONFIRMED_FRAUD || this == FALSE_POSITIVE;
    }
}
