package com.sentinelx.entity;

public enum TransactionType {
    PAYMENT, TRANSFER, WITHDRAWAL, DEPOSIT, REFUND;

    public boolean isDebit() {
        return this == PAYMENT || this == TRANSFER || this == WITHDRAWAL;
    }
}
