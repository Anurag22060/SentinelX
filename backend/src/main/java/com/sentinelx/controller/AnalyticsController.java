package com.sentinelx.controller;

import com.sentinelx.dto.CommonDtos.*;
import com.sentinelx.service.AnalyticsService;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@Tag(name = "Analytics and audit")
public class AnalyticsController {
    private final AnalyticsService service;

    public AnalyticsController(AnalyticsService service) {
        this.service = service;
    }

    @GetMapping("/analytics/summary")
    public SummaryResponse summary(@RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to) {
        return service.summary(AnalyticsService.Range.of(from, to));
    }

    @GetMapping("/analytics/trends")
    public List<TrendPoint> trends(@RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to) {
        return service.trends(AnalyticsService.Range.of(from, to));
    }

    @GetMapping("/analytics/risk-distribution")
    public RiskDistribution riskDistribution(@RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to) {
        return service.riskDistribution(AnalyticsService.Range.of(from, to));
    }

    @GetMapping("/analytics/security-events")
    public List<AuditResponse> securityEvents() {
        return service.securityEvents();
    }

    @GetMapping("/audit-logs")
    @PreAuthorize("hasAnyRole('ADMIN','AUDITOR')")
    public PageResponse<AuditResponse> auditLog(@RequestParam(required = false) String actor,
            @RequestParam(required = false) String action, @RequestParam(required = false) String entityType,
            @RequestParam(required = false) String entityId, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size) {
        return service.auditLog(actor, action, entityType, entityId, page, size);
    }
}
