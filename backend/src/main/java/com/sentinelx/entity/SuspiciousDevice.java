package com.sentinelx.entity;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Entity @Table(name = "suspicious_devices") @Getter @Setter
public class SuspiciousDevice {
    @Id
    private String deviceId;
    private String reason;
    private String addedBy;
    private Instant createdAt;
}
