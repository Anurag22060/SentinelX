package com.sentinelx.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.springframework.data.domain.Page;

public final class CommonDtos {
    private CommonDtos() {
    }

    public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {
        public static <S, T> PageResponse<T> of(Page<S> source, Function<S, T> mapper) {
            return new PageResponse<>(source.getContent().stream().map(mapper).toList(), source.getNumber(),
                    source.getSize(), source.getTotalElements(), source.getTotalPages());
        }
    }

    public record AuditResponse(Long id, String actor, String action, String entityType, String entityId,
                                String detail, Instant createdAt) {
    }

    public record SummaryResponse(LocalDate from, LocalDate to, long totalTransactions, BigDecimal totalValue,
                                  long suspiciousTransactions, long blockedTransactions, long highRiskAccounts,
                                  long pendingInvestigations, long openAlerts) {
    }

    public record TrendPoint(LocalDate date, long total, long suspicious, long blocked, BigDecimal value) {
    }

    public record RiskDistribution(Map<String, Long> levels) {
    }
}
