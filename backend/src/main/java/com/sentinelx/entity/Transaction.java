package com.sentinelx.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity @Table(name = "transactions") @Getter @Setter
public class Transaction {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String reference;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Account account;
    private BigDecimal amount;
    @JdbcTypeCode(SqlTypes.CHAR)
    private String currency;
    @Enumerated(EnumType.STRING)
    private TransactionType type;
    private String merchant;
    @JdbcTypeCode(SqlTypes.CHAR)
    private String country;
    private String city;
    private String deviceId;
    private String deviceInfo;
    private Instant occurredAt;
    @Enumerated(EnumType.STRING)
    private TransactionStatus status;
    private String failureReason;
    private int riskScore;
    private boolean cleared;
    private String idempotencyKey;
    private String requestHash;
    private String createdBy;
    private String decidedBy;
    private Instant decidedAt;
    private String decisionNote;

    @ElementCollection
    @CollectionTable(name = "transaction_rule_hits", joinColumns = @JoinColumn(name = "transaction_id"))
    private List<RuleHit> ruleHits = new ArrayList<>();
}
