package com.sentinelx.controller;

import com.sentinelx.dto.AccountDtos.*;
import com.sentinelx.dto.CommonDtos.PageResponse;
import com.sentinelx.entity.AccountStatus;
import com.sentinelx.service.AccountService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/accounts")
@Tag(name = "Accounts")
public class AccountController {
    private static final String OPERATORS = "hasAnyRole('ADMIN','FRAUD_ANALYST')";
    private final AccountService service;

    public AccountController(AccountService service) {
        this.service = service;
    }

    @GetMapping
    public PageResponse<AccountResponse> search(@RequestParam(required = false) String query,
            @RequestParam(required = false) AccountStatus status, @RequestParam(required = false) Integer minRisk,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return service.search(query, status, minRisk, page, size);
    }

    @GetMapping("/{number}")
    public AccountResponse get(@PathVariable String number) {
        return service.get(number);
    }

    @PostMapping
    @PreAuthorize(OPERATORS)
    @ResponseStatus(HttpStatus.CREATED)
    public AccountResponse create(@Valid @RequestBody CreateAccountRequest request) {
        return service.create(request);
    }

    @PutMapping("/{number}")
    @PreAuthorize(OPERATORS)
    public AccountResponse update(@PathVariable String number, @Valid @RequestBody UpdateAccountRequest request) {
        return service.update(number, request);
    }

    @PostMapping("/{number}/freeze")
    @PreAuthorize(OPERATORS)
    public AccountResponse freeze(@PathVariable String number, @Valid @RequestBody StatusChangeRequest request) {
        return service.freeze(number, request.reason());
    }

    @PostMapping("/{number}/unfreeze")
    @PreAuthorize(OPERATORS)
    public AccountResponse unfreeze(@PathVariable String number, @Valid @RequestBody StatusChangeRequest request) {
        return service.unfreeze(number, request.reason());
    }

    @DeleteMapping("/{number}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void close(@PathVariable String number) {
        service.close(number);
    }
}
