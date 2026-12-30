package com.sentinelx.repository;

import com.sentinelx.entity.AlertStatus;
import com.sentinelx.entity.FraudAlert;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FraudAlertRepository extends JpaRepository<FraudAlert, Long> {
    Optional<FraudAlert> findByReference(String reference);
    Optional<FraudAlert> findByTransactionId(Long transactionId);

    @EntityGraph(attributePaths = {"transaction", "account"})
    Page<FraudAlert> findByStatus(AlertStatus status, Pageable pageable);
}
