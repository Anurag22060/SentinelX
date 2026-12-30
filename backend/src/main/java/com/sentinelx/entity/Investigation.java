package com.sentinelx.entity;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Entity @Table(name = "investigations") @Getter @Setter
public class Investigation {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String reference;
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    private FraudAlert alert;
    @Enumerated(EnumType.STRING)
    private InvestigationStatus status = InvestigationStatus.OPEN;
    @Enumerated(EnumType.STRING)
    private Priority priority;
    private String assignee;
    private String createdBy;
    private Instant createdAt;
    private Instant closedAt;
}
