package com.sentinelx.entity;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Entity @Table(name = "investigation_events") @Getter @Setter
public class InvestigationEvent {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long investigationId;
    private String type;
    private String detail;
    private String actor;
    private Instant createdAt;
}
