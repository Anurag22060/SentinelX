package com.sentinelx.controller;

import com.sentinelx.dto.CommonDtos.PageResponse;
import com.sentinelx.dto.FraudDtos.AlertResponse;
import com.sentinelx.dto.InvestigationDtos.*;
import com.sentinelx.entity.AlertStatus;
import com.sentinelx.entity.InvestigationStatus;
import com.sentinelx.service.InvestigationService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@Tag(name = "Alerts and investigations")
public class InvestigationController {
    private static final String STAFF = "hasAnyRole('ADMIN','FRAUD_ANALYST','INVESTIGATOR')";
    private final InvestigationService service;

    public InvestigationController(InvestigationService service) {
        this.service = service;
    }

    @GetMapping("/alerts")
    public PageResponse<AlertResponse> alerts(@RequestParam(required = false) AlertStatus status,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return service.alerts(status, page, size);
    }

    @GetMapping("/alerts/{reference}")
    public AlertResponse alert(@PathVariable String reference) {
        return service.alert(reference);
    }

    @GetMapping("/investigations")
    public PageResponse<InvestigationResponse> list(@RequestParam(required = false) InvestigationStatus status,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return service.list(status, page, size);
    }

    @GetMapping("/investigations/{reference}")
    public InvestigationResponse get(@PathVariable String reference) {
        return service.get(reference);
    }

    @PostMapping("/investigations")
    @PreAuthorize(STAFF)
    @ResponseStatus(HttpStatus.CREATED)
    public InvestigationResponse create(@Valid @RequestBody CreateInvestigationRequest request) {
        return service.create(request);
    }

    @PatchMapping("/investigations/{reference}/assignee")
    @PreAuthorize(STAFF)
    public InvestigationResponse assign(@PathVariable String reference, @Valid @RequestBody AssignRequest request) {
        return service.assign(reference, request.assignee());
    }

    @PostMapping("/investigations/{reference}/notes")
    @PreAuthorize(STAFF)
    @ResponseStatus(HttpStatus.CREATED)
    public InvestigationResponse note(@PathVariable String reference, @Valid @RequestBody NoteRequest request) {
        return service.addNote(reference, request.note());
    }

    @PatchMapping("/investigations/{reference}/priority")
    @PreAuthorize(STAFF)
    public InvestigationResponse priority(@PathVariable String reference,
            @Valid @RequestBody PriorityRequest request) {
        return service.priority(reference, request.priority());
    }

    @PatchMapping("/investigations/{reference}/status")
    @PreAuthorize(STAFF)
    public InvestigationResponse status(@PathVariable String reference, @Valid @RequestBody StatusRequest request) {
        return service.status(reference, request);
    }
}
