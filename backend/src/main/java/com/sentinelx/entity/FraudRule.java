package com.sentinelx.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

@Entity @Table(name = "fraud_rules") @Getter @Setter
public class FraudRule {
    @Id
    private String code;
    private String name;
    private String description;
    private boolean enabled;
    private int weight;
    private BigDecimal threshold;
    private Integer windowSeconds;
}
