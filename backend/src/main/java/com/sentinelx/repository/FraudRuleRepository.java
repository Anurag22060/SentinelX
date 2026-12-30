package com.sentinelx.repository;

import com.sentinelx.entity.FraudRule;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FraudRuleRepository extends JpaRepository<FraudRule, String> {
}
