package com.sentinelx.service;

import com.sentinelx.dto.CommonDtos.PageResponse;
import com.sentinelx.dto.FraudDtos.AlertResponse;
import com.sentinelx.dto.InvestigationDtos.*;
import com.sentinelx.entity.*;
import com.sentinelx.exception.ApiException;
import com.sentinelx.mapper.Mapper;
import com.sentinelx.repository.*;
import com.sentinelx.security.CurrentUser;
import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InvestigationService {
    private final InvestigationRepository investigations;
    private final InvestigationEventRepository events;
    private final FraudAlertRepository alerts;
    private final AccountRepository accounts;
    private final UserRepository users;
    private final TransactionService transactionService;
    private final AccountService accountService;
    private final AuditService audit;

    public InvestigationService(InvestigationRepository investigations, InvestigationEventRepository events,
            FraudAlertRepository alerts, AccountRepository accounts, UserRepository users,
            TransactionService transactionService, AccountService accountService, AuditService audit) {
        this.investigations = investigations;
        this.events = events;
        this.alerts = alerts;
        this.accounts = accounts;
        this.users = users;
        this.transactionService = transactionService;
        this.accountService = accountService;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public PageResponse<AlertResponse> alerts(AlertStatus status, int page, int size) {
        var pageable = Paging.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt", "id"));
        var result = status == null ? alerts.findAll(pageable) : alerts.findByStatus(status, pageable);
        return PageResponse.of(result, this::toAlert);
    }

    @Transactional(readOnly = true)
    public AlertResponse alert(String reference) {
        return toAlert(requireAlert(reference));
    }

    private AlertResponse toAlert(FraudAlert a) {
        return Mapper.alert(a, investigations.findByAlertId(a.getId()).map(Investigation::getReference).orElse(null));
    }

    @Transactional(readOnly = true)
    public PageResponse<InvestigationResponse> list(InvestigationStatus status, int page, int size) {
        var pageable = Paging.of(page, size, Sort.by(Sort.Direction.DESC, "id"));
        var result = status == null ? investigations.findAll(pageable) : investigations.findByStatus(status, pageable);
        return PageResponse.of(result, i -> response(i, List.of()));
    }

    @Transactional(readOnly = true)
    public InvestigationResponse get(String reference) {
        return detail(require(reference));
    }

    @Transactional
    public InvestigationResponse create(CreateInvestigationRequest request) {
        FraudAlert alert = requireAlert(request.alertReference());
        if (investigations.findByAlertId(alert.getId()).isPresent()) {
            throw ApiException.conflict("INVESTIGATION_EXISTS", "This alert already has an investigation");
        }
        if (alert.getStatus() != AlertStatus.OPEN) {
            throw ApiException.conflict("ALERT_NOT_OPEN", "Alert is " + alert.getStatus());
        }
        Investigation i = new Investigation();
        i.setReference(References.next("INV"));
        i.setAlert(alert);
        i.setPriority(request.priority() != null ? request.priority()
                : Priority.valueOf(RiskLevel.of(alert.getRiskScore()).name()));
        i.setCreatedBy(CurrentUser.username());
        i.setCreatedAt(Instant.now());
        if (request.assignee() != null && !request.assignee().isBlank()) {
            i.setAssignee(requireAssignable(request.assignee()));
        }
        investigations.save(i);
        alert.setStatus(AlertStatus.INVESTIGATING);
        history(i, "CREATED", "Opened from alert " + alert.getReference() + " with priority " + i.getPriority());
        if (i.getAssignee() != null) history(i, "ASSIGNED", "Assigned to " + i.getAssignee());
        return detail(i);
    }

    @Transactional
    public InvestigationResponse assign(String reference, String assignee) {
        Investigation i = requireOpen(reference);
        if (CurrentUser.hasRole("INVESTIGATOR") && !CurrentUser.username().equals(assignee)) {
            throw new org.springframework.security.access.AccessDeniedException("Investigators may only self-assign");
        }
        i.setAssignee(requireAssignable(assignee));
        history(i, "ASSIGNED", "Assigned to " + assignee);
        return detail(i);
    }

    @Transactional
    public InvestigationResponse addNote(String reference, String note) {
        Investigation i = requireOpen(reference);
        history(i, "NOTE", note);
        return detail(i);
    }

    @Transactional
    public InvestigationResponse priority(String reference, Priority priority) {
        Investigation i = requireOpen(reference);
        history(i, "PRIORITY", "Priority changed from " + i.getPriority() + " to " + priority);
        i.setPriority(priority);
        return detail(i);
    }

    @Transactional
    public InvestigationResponse status(String reference, StatusRequest request) {
        Investigation i = require(reference);
        InvestigationStatus target = request.status();
        if (!i.getStatus().allowedNext().contains(target)) {
            throw ApiException.conflict("INVALID_STATUS_TRANSITION",
                    "Cannot move from " + i.getStatus() + " to " + target);
        }
        if (target.isDecision() && !(CurrentUser.hasRole("ADMIN") || CurrentUser.hasRole("INVESTIGATOR"))) {
            throw new org.springframework.security.access.AccessDeniedException("Only investigators decide outcomes");
        }
        if ((target.isDecision()) && (request.comment() == null || request.comment().isBlank())) {
            throw ApiException.rule("COMMENT_REQUIRED", "A comment is required to record a decision");
        }
        InvestigationStatus previous = i.getStatus();
        if (target.isDecision()) applyDecision(i.getAlert(), target, request.comment());
        i.setStatus(target);
        if (target == InvestigationStatus.CLOSED) i.setClosedAt(Instant.now());
        String comment = request.comment() == null || request.comment().isBlank() ? "" : ": " + request.comment();
        history(i, "STATUS", previous + " -> " + target + comment);
        return detail(i);
    }

    private void applyDecision(FraudAlert alert, InvestigationStatus decision, String comment) {
        boolean fraud = decision == InvestigationStatus.CONFIRMED_FRAUD;
        Transaction t = alert.getTransaction();
        Account account = accounts.lockByAccountNumber(alert.getAccount().getAccountNumber()).orElseThrow();
        if (t.getStatus() == TransactionStatus.FLAGGED) {
            transactionService.resolveHeld(account, t, !fraud, CurrentUser.username(), comment);
        } else if (!fraud) {
            t.setCleared(true); // a blocked transaction never moved funds; it only stops counting as risk
        }
        alert.setStatus(fraud ? AlertStatus.CONFIRMED_FRAUD : AlertStatus.FALSE_POSITIVE);
        alert.setResolvedAt(Instant.now());
        if (fraud && account.getStatus() == AccountStatus.ACTIVE) {
            accountService.applyFreeze(account, "Confirmed fraud on " + t.getReference());
        }
        alerts.flush();
        transactionService.refreshAccountRisk(account, Instant.now());
    }

    private String requireAssignable(String username) {
        return users.findByUsername(username)
                .filter(u -> u.isEnabled() && (u.getRole() == Role.INVESTIGATOR || u.getRole() == Role.ADMIN))
                .map(User::getUsername)
                .orElseThrow(() -> ApiException.rule("INVALID_ASSIGNEE", username + " is not an active investigator"));
    }

    private void history(Investigation i, String type, String detail) {
        InvestigationEvent e = new InvestigationEvent();
        e.setInvestigationId(i.getId());
        e.setType(type);
        e.setDetail(detail);
        e.setActor(CurrentUser.username());
        e.setCreatedAt(Instant.now());
        events.save(e);
        audit.record("INVESTIGATION_" + type, "INVESTIGATION", i.getReference(), detail);
    }

    private InvestigationResponse detail(Investigation i) {
        return response(i, events.findByInvestigationIdOrderById(i.getId()).stream()
                .map(e -> new EventResponse(e.getType(), e.getDetail(), e.getActor(), e.getCreatedAt())).toList());
    }

    private static InvestigationResponse response(Investigation i, List<EventResponse> history) {
        FraudAlert a = i.getAlert();
        return new InvestigationResponse(i.getReference(), i.getStatus(), i.getPriority(), i.getAssignee(),
                i.getCreatedBy(), i.getCreatedAt(), i.getClosedAt(), a.getReference(),
                a.getTransaction().getReference(), a.getAccount().getAccountNumber(), a.getRiskScore(),
                i.getStatus().allowedNext().stream().sorted().toList(), history);
    }

    private Investigation require(String reference) {
        return investigations.findByReference(reference)
                .orElseThrow(() -> ApiException.notFound("Investigation", reference));
    }

    private Investigation requireOpen(String reference) {
        Investigation i = require(reference);
        if (i.getStatus() == InvestigationStatus.CLOSED) {
            throw ApiException.conflict("INVESTIGATION_CLOSED", "A closed investigation cannot be changed");
        }
        return i;
    }

    private FraudAlert requireAlert(String reference) {
        return alerts.findByReference(reference).orElseThrow(() -> ApiException.notFound("Alert", reference));
    }
}
