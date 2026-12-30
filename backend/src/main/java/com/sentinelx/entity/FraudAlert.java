package com.sentinelx.entity;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Entity @Table(name = "fraud_alerts") @Getter @Setter
public class FraudAlert {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String reference;
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    private Transaction transaction;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Account account;
    private int riskScore;
    @Enumerated(EnumType.STRING)
    private AlertStatus status = AlertStatus.OPEN;
    private String summary;
    private Instant createdAt;
    private Instant resolvedAt;
}
