package com.sentinelx.repository;

import com.sentinelx.entity.FraudSettings;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FraudSettingsRepository extends JpaRepository<FraudSettings, Integer> {
}
