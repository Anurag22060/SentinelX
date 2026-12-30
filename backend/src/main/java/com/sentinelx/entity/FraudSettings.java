package com.sentinelx.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity @Table(name = "fraud_settings") @Getter @Setter
public class FraudSettings {
    @Id
    private Integer id;
    private int flagThreshold;
    private int blockThreshold;
}
