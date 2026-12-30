package com.sentinelx.repository;

import com.sentinelx.entity.Transaction;
import com.sentinelx.entity.TransactionStatus;
import com.sentinelx.entity.TransactionType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface TransactionRepository extends JpaRepository<Transaction, Long>, JpaSpecificationExecutor<Transaction> {
    Optional<Transaction> findByReference(String reference);
    Optional<Transaction> findByIdempotencyKey(String key);

    @Query("select t.account.accountNumber from Transaction t where t.reference = :reference")
    Optional<String> findAccountNumber(@Param("reference") String reference);

    @Query("select count(t) from Transaction t where t.account.id = :accountId and t.occurredAt >= :since and t.status <> 'FAILED'")
    long countAttempts(@Param("accountId") Long accountId, @Param("since") Instant since);

    @Query("select count(t) from Transaction t where t.account.id = :accountId and t.occurredAt >= :since and t.status = 'FAILED'")
    long countFailures(@Param("accountId") Long accountId, @Param("since") Instant since);

    @Query("select t.amount from Transaction t where t.account.id = :accountId and t.status = 'APPROVED' order by t.occurredAt desc")
    List<BigDecimal> recentApprovedAmounts(@Param("accountId") Long accountId, Pageable page);

    @Query("select count(t) > 0 from Transaction t where t.account.id = :accountId and t.country = :country and t.status = 'APPROVED'")
    boolean hasApprovedInCountry(@Param("accountId") Long accountId, @Param("country") String country);

    @Query("select coalesce(sum(t.amount), 0) from Transaction t where t.account.id = :accountId and t.occurredAt >= :since "
            + "and t.type in :types and t.status in ('APPROVED','FLAGGED')")
    BigDecimal sumDebits(@Param("accountId") Long accountId, @Param("since") Instant since,
                         @Param("types") List<TransactionType> types);

    @Query("select coalesce(max(t.riskScore), 0) from Transaction t where t.account.id = :accountId "
            + "and t.occurredAt >= :since and t.cleared = false")
    int maxOpenRisk(@Param("accountId") Long accountId, @Param("since") Instant since);

    long countByStatusAndOccurredAtBetween(TransactionStatus status, Instant from, Instant to);

    /** Rows of [occurredAt, amount, status, riskScore] used for dashboard aggregation. */
    @Query("select t.occurredAt, t.amount, t.status, t.riskScore from Transaction t where t.occurredAt between :from and :to")
    List<Object[]> analyticsRows(@Param("from") Instant from, @Param("to") Instant to);
}
