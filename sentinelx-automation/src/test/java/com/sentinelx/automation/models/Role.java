package com.sentinelx.automation.models;

public enum Role {
    ADMIN("admin"), FRAUD_ANALYST("analyst"), INVESTIGATOR("investigator"), AUDITOR("auditor");

    private final String username;

    Role(String username) {
        this.username = username;
    }

    /** Seeded demo user holding this role. */
    public String username() {
        return username;
    }
}
