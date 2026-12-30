package com.sentinelx.controller;

import com.sentinelx.dto.CommonDtos.PageResponse;
import com.sentinelx.dto.TransactionDtos.*;
import com.sentinelx.entity.TransactionStatus;
import com.sentinelx.entity.TransactionType;
import com.sentinelx.exception.ApiException;
import com.sentinelx.service.TransactionService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/transactions")
@Tag(name = "Transactions")
public class TransactionController {
    private static final String OPERATORS = "hasAnyRole('ADMIN','FRAUD_ANALYST')";
    private final TransactionService service;

    public TransactionController(TransactionService service) {
        this.service = service;
    }

    /**
     * 201 for a new transaction, 200 when an Idempotency-Key is replayed. A refused attempt is stored
     * as FAILED and reported as 422 with the refusal reason as the error code.
     */
    @PostMapping
    @PreAuthorize(OPERATORS)
    public ResponseEntity<TransactionResponse> create(@Valid @RequestBody CreateTransactionRequest request,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey) {
        TransactionService.Result result = service.create(request, idempotencyKey);
        TransactionResponse t = result.transaction();
        if (t.status() == TransactionStatus.FAILED) {
            throw ApiException.rule(t.failureReason(), "Transaction " + t.reference() + " was refused");
        }
        if (result.replayed()) {
            return ResponseEntity.ok().header("Idempotent-Replayed", "true").body(t);
        }
        return ResponseEntity.created(URI.create("/api/transactions/" + t.reference())).body(t);
    }

    @PostMapping("/batch")
    @PreAuthorize(OPERATORS)
    @ResponseStatus(HttpStatus.CREATED)
    public List<TransactionResponse> batch(@Valid @RequestBody BatchRequest request) {
        return service.createBatch(request);
    }

    @GetMapping
    public PageResponse<TransactionResponse> search(
            @RequestParam(required = false) String query, @RequestParam(required = false) String accountNumber,
            @RequestParam(required = false) TransactionStatus status,
            @RequestParam(required = false) TransactionType type, @RequestParam(required = false) Integer minRisk,
            @RequestParam(required = false) BigDecimal minAmount, @RequestParam(required = false) BigDecimal maxAmount,
            @RequestParam(required = false) Instant from, @RequestParam(required = false) Instant to,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "occurredAt") String sort,
            @RequestParam(defaultValue = "desc") String direction) {
        return service.search(new TransactionService.Filter(query, accountNumber, status, type, minRisk, minAmount,
                maxAmount, from, to), page, size, sort, direction);
    }

    @GetMapping("/{reference}")
    public TransactionResponse get(@PathVariable String reference) {
        return service.get(reference);
    }

    @PatchMapping("/{reference}/approve")
    @PreAuthorize(OPERATORS)
    public TransactionResponse approve(@PathVariable String reference,
            @Valid @RequestBody(required = false) DecisionRequest request) {
        return service.approve(reference, request == null ? null : request.note());
    }

    @PatchMapping("/{reference}/reject")
    @PreAuthorize(OPERATORS)
    public TransactionResponse reject(@PathVariable String reference,
            @Valid @RequestBody(required = false) DecisionRequest request) {
        return service.reject(reference, request == null ? null : request.note());
    }
}
