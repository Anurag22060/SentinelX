package com.sentinelx.service;

import com.sentinelx.dto.CommonDtos.*;
import com.sentinelx.entity.*;
import com.sentinelx.exception.ApiException;
import com.sentinelx.mapper.Mapper;
import com.sentinelx.repository.*;
import java.math.BigDecimal;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Dashboard figures. All day boundaries are UTC. */
@Service
@Transactional(readOnly = true)
public class AnalyticsService {
    private static final List<String> SECURITY_ACTIONS = List.of("LOGIN_FAILED", "ACCESS_DENIED", "ACCOUNT_FROZEN",
            "ACCOUNT_UNFROZEN", "ALERT_RAISED", "TRANSACTION_REFUSED", "DEVICE_BLACKLISTED", "RULE_UPDATED");

    private final TransactionRepository transactions;
    private final AccountRepository accounts;
    private final InvestigationRepository investigations;
    private final FraudAlertRepository alerts;
    private final AuditLogRepository auditLogs;

    public AnalyticsService(TransactionRepository transactions, AccountRepository accounts,
            InvestigationRepository investigations, FraudAlertRepository alerts, AuditLogRepository auditLogs) {
        this.transactions = transactions;
        this.accounts = accounts;
        this.investigations = investigations;
        this.alerts = alerts;
        this.auditLogs = auditLogs;
    }

    public record Range(LocalDate from, LocalDate to) {
        public static Range of(LocalDate from, LocalDate to) {
            LocalDate end = to != null ? to : LocalDate.now(ZoneOffset.UTC);
            LocalDate start = from != null ? from : end.minusDays(29);
            if (start.isAfter(end) || ChronoUnit.DAYS.between(start, end) > 366) {
                throw ApiException.rule("INVALID_DATE_RANGE", "'from' must be before 'to' and within 366 days");
            }
            return new Range(start, end);
        }

        Instant start() {
            return from.atStartOfDay(ZoneOffset.UTC).toInstant();
        }

        Instant end() {
            return to.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().minusNanos(1000);
        }
    }

    public SummaryResponse summary(Range range) {
        List<TrendPoint> days = trends(range);
        long total = days.stream().mapToLong(TrendPoint::total).sum();
        BigDecimal value = days.stream().map(TrendPoint::value).reduce(BigDecimal.ZERO, BigDecimal::add);
        long suspicious = days.stream().mapToLong(TrendPoint::suspicious).sum();
        long blocked = days.stream().mapToLong(TrendPoint::blocked).sum();
        return new SummaryResponse(range.from(), range.to(), total, value, suspicious, blocked,
                accounts.countByRiskScoreGreaterThanEqualAndStatusNot(60, AccountStatus.CLOSED),
                investigations.countByStatusIn(List.of(InvestigationStatus.OPEN, InvestigationStatus.UNDER_INVESTIGATION)),
                alerts.findByStatus(AlertStatus.OPEN, Paging.of(0, 1, Sort.unsorted())).getTotalElements());
    }

    /** One point per day, including empty days. "Suspicious" means risk score 60 or higher. */
    public List<TrendPoint> trends(Range range) {
        Map<LocalDate, long[]> counts = new LinkedHashMap<>();
        Map<LocalDate, BigDecimal> values = new HashMap<>();
        range.from().datesUntil(range.to().plusDays(1)).forEach(d -> counts.put(d, new long[3]));
        for (Object[] row : transactions.analyticsRows(range.start(), range.end())) {
            LocalDate day = LocalDate.ofInstant((Instant) row[0], ZoneOffset.UTC);
            TransactionStatus status = (TransactionStatus) row[2];
            long[] c = counts.get(day);
            c[0]++;
            if ((int) row[3] >= 60) c[1]++;
            if (status == TransactionStatus.BLOCKED) c[2]++;
            if (status != TransactionStatus.FAILED) values.merge(day, (BigDecimal) row[1], BigDecimal::add);
        }
        return counts.entrySet().stream().map(e -> new TrendPoint(e.getKey(), e.getValue()[0], e.getValue()[1],
                e.getValue()[2], values.getOrDefault(e.getKey(), BigDecimal.ZERO))).toList();
    }

    public RiskDistribution riskDistribution(Range range) {
        Map<String, Long> levels = new LinkedHashMap<>();
        for (RiskLevel level : RiskLevel.values()) levels.put(level.name(), 0L);
        for (Object[] row : transactions.analyticsRows(range.start(), range.end())) {
            levels.merge(RiskLevel.of((int) row[3]).name(), 1L, Long::sum);
        }
        return new RiskDistribution(levels);
    }

    public List<AuditResponse> securityEvents() {
        return auditLogs.findTop12ByActionInOrderByIdDesc(SECURITY_ACTIONS).stream().map(Mapper::audit).toList();
    }

    public PageResponse<AuditResponse> auditLog(String actor, String action, String entityType, String entityId,
            int page, int size) {
        Specification<AuditLog> spec = (root, q, cb) -> cb.and(java.util.stream.Stream.of(
                        new String[]{"actor", actor}, new String[]{"action", action},
                        new String[]{"entityType", entityType}, new String[]{"entityId", entityId})
                .filter(p -> p[1] != null && !p[1].isBlank())
                .map(p -> cb.equal(root.get(p[0]), p[1].trim()))
                .toArray(jakarta.persistence.criteria.Predicate[]::new));
        return PageResponse.of(auditLogs.findAll(spec, Paging.of(page, size, Sort.by(Sort.Direction.DESC, "id"))),
                Mapper::audit);
    }
}
