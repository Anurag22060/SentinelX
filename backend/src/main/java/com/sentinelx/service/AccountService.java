package com.sentinelx.service;

import com.sentinelx.dto.AccountDtos.*;
import com.sentinelx.dto.CommonDtos.PageResponse;
import com.sentinelx.entity.Account;
import com.sentinelx.entity.AccountStatus;
import com.sentinelx.exception.ApiException;
import com.sentinelx.mapper.Mapper;
import com.sentinelx.repository.AccountRepository;
import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountService {
    private static final BigDecimal DEFAULT_SINGLE_LIMIT = new BigDecimal("50000.00");
    private static final BigDecimal DEFAULT_DAILY_LIMIT = new BigDecimal("100000.00");

    private final AccountRepository accounts;
    private final AuditService audit;

    public AccountService(AccountRepository accounts, AuditService audit) {
        this.accounts = accounts;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public PageResponse<AccountResponse> search(String query, AccountStatus status, Integer minRisk, int page, int size) {
        Specification<Account> spec = (root, q, cb) -> {
            List<Predicate> all = new ArrayList<>();
            if (query != null && !query.isBlank()) {
                String like = "%" + query.trim().toLowerCase() + "%";
                all.add(cb.or(cb.like(cb.lower(root.get("accountNumber")), like),
                        cb.like(cb.lower(root.get("holderName")), like)));
            }
            if (status != null) all.add(cb.equal(root.get("status"), status));
            if (minRisk != null) all.add(cb.greaterThanOrEqualTo(root.get("riskScore"), minRisk));
            return cb.and(all.toArray(Predicate[]::new));
        };
        return PageResponse.of(accounts.findAll(spec, Paging.of(page, size, Sort.by(Sort.Direction.DESC, "id"))),
                Mapper::account);
    }

    @Transactional(readOnly = true)
    public AccountResponse get(String number) {
        return Mapper.account(accounts.findByAccountNumber(number)
                .orElseThrow(() -> ApiException.notFound("Account", number)));
    }

    @Transactional
    public AccountResponse create(CreateAccountRequest r) {
        Account a = new Account();
        a.setAccountNumber(References.accountNumber());
        a.setHolderName(r.holderName().trim());
        a.setCurrency(r.currency());
        a.setBalance(r.openingBalance());
        a.setSingleTxnLimit(r.singleTxnLimit() != null ? r.singleTxnLimit() : DEFAULT_SINGLE_LIMIT);
        a.setDailyLimit(r.dailyLimit() != null ? r.dailyLimit() : DEFAULT_DAILY_LIMIT);
        a.setHomeCountry(r.homeCountry());
        a.setCreatedAt(Instant.now());
        requireConsistentLimits(a.getSingleTxnLimit(), a.getDailyLimit());
        accounts.save(a);
        audit.record("ACCOUNT_CREATED", "ACCOUNT", a.getAccountNumber(), "holder=" + a.getHolderName());
        return Mapper.account(a);
    }

    @Transactional
    public AccountResponse update(String number, UpdateAccountRequest r) {
        Account a = lock(number);
        requireNotClosed(a);
        requireConsistentLimits(r.singleTxnLimit(), r.dailyLimit());
        a.setHolderName(r.holderName().trim());
        a.setSingleTxnLimit(r.singleTxnLimit());
        a.setDailyLimit(r.dailyLimit());
        a.setHomeCountry(r.homeCountry());
        audit.record("ACCOUNT_UPDATED", "ACCOUNT", number,
                "single=" + r.singleTxnLimit() + " daily=" + r.dailyLimit() + " home=" + r.homeCountry());
        return Mapper.account(a);
    }

    @Transactional
    public AccountResponse freeze(String number, String reason) {
        Account a = lock(number);
        requireNotClosed(a);
        if (a.getStatus() == AccountStatus.FROZEN) {
            throw ApiException.conflict("ALREADY_FROZEN", "Account is already frozen");
        }
        applyFreeze(a, reason);
        return Mapper.account(a);
    }

    /** Shared with the investigation workflow; the caller must hold the account lock. */
    void applyFreeze(Account a, String reason) {
        a.setStatus(AccountStatus.FROZEN);
        a.setStatusReason(reason);
        audit.record("ACCOUNT_FROZEN", "ACCOUNT", a.getAccountNumber(), reason);
    }

    @Transactional
    public AccountResponse unfreeze(String number, String reason) {
        Account a = lock(number);
        if (a.getStatus() != AccountStatus.FROZEN) {
            throw ApiException.conflict("NOT_FROZEN", "Account is not frozen");
        }
        a.setStatus(AccountStatus.ACTIVE);
        a.setStatusReason(null);
        audit.record("ACCOUNT_UNFROZEN", "ACCOUNT", number, reason);
        return Mapper.account(a);
    }

    @Transactional
    public void close(String number) {
        Account a = lock(number);
        requireNotClosed(a);
        if (a.getBalance().signum() != 0 || a.getHeldAmount().signum() != 0) {
            throw ApiException.rule("ACCOUNT_NOT_EMPTY", "Only an account with zero balance can be closed");
        }
        a.setStatus(AccountStatus.CLOSED);
        audit.record("ACCOUNT_CLOSED", "ACCOUNT", number, null);
    }

    private Account lock(String number) {
        return accounts.lockByAccountNumber(number).orElseThrow(() -> ApiException.notFound("Account", number));
    }

    private static void requireNotClosed(Account a) {
        if (a.getStatus() == AccountStatus.CLOSED) {
            throw ApiException.rule("ACCOUNT_CLOSED", "Account is closed");
        }
    }

    private static void requireConsistentLimits(BigDecimal single, BigDecimal daily) {
        if (single.compareTo(daily) > 0) {
            throw ApiException.rule("INVALID_LIMITS", "Single transaction limit cannot exceed the daily limit");
        }
    }
}
