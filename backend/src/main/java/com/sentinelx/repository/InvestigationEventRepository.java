package com.sentinelx.repository;

import com.sentinelx.entity.InvestigationEvent;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InvestigationEventRepository extends JpaRepository<InvestigationEvent, Long> {
    List<InvestigationEvent> findByInvestigationIdOrderById(Long investigationId);
}
