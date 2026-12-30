package com.sentinelx.repository;

import com.sentinelx.entity.Investigation;
import com.sentinelx.entity.InvestigationStatus;
import java.util.Collection;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InvestigationRepository extends JpaRepository<Investigation, Long> {
    Optional<Investigation> findByReference(String reference);
    Optional<Investigation> findByAlertId(Long alertId);
    Page<Investigation> findByStatus(InvestigationStatus status, Pageable pageable);
    long countByStatusIn(Collection<InvestigationStatus> statuses);
}
