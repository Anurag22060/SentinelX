package com.sentinelx.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity @Table(name = "accounts") @Getter @Setter
public class Account {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String accountNumber;
    private String holderName;
    @JdbcTypeCode(SqlTypes.CHAR)
    private String currency;
    private BigDecimal balance;
    private BigDecimal heldAmount = BigDecimal.ZERO;
    private BigDecimal singleTxnLimit;
    private BigDecimal dailyLimit;
    @JdbcTypeCode(SqlTypes.CHAR)
    private String homeCountry;
    @Enumerated(EnumType.STRING)
    private AccountStatus status = AccountStatus.ACTIVE;
    private String statusReason;
    private int riskScore;
    private Instant createdAt;

    public BigDecimal availableBalance() {
        return balance.subtract(heldAmount);
    }
}
