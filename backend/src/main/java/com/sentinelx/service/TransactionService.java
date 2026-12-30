package com.sentinelx.service;

import com.sentinelx.dto.CommonDtos.PageResponse;
import com.sentinelx.dto.TransactionDtos.*;
import com.sentinelx.entity.*;
import com.sentinelx.exception.ApiException;
import com.sentinelx.fraud.FraudEngine;
import com.sentinelx.fraud.RuleContext;
import com.sentinelx.mapper.Mapper;
import com.sentinelx.repository.*;
import com.sentinelx.security.CurrentUser;
import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TransactionService {
    private static final Duration ACCOUNT_RISK_WINDOW = Duration.ofDays(30);
    private static final Set<String> SORTABLE = Set.of("occurredAt", "amount", "riskScore", "status");
    private static final List<TransactionType> DEBITS =
            Arrays.stream(TransactionType.values()).filter(TransactionType::isDebit).toList();

    private final TransactionRepository transactions;
    private final AccountRepository accounts;
    private final FraudAlertRepository alerts;
    private final InvestigationRepository investigations;
    private final FraudRuleRepository rules;
    private final FraudSettingsRepository settings;
    private final SuspiciousDeviceRepository devices;
    private final FraudEngine engine;
    private final AuditService audit;

    public TransactionService(TransactionRepository transactions, AccountRepository accounts,
            FraudAlertRepository alerts, InvestigationRepository investigations, FraudRuleRepository rules,
            FraudSettingsRepository settings, SuspiciousDeviceRepository devices, FraudEngine engine,
            AuditService audit) {
        this.transactions = transactions;
        this.accounts = accounts;
        this.alerts = alerts;
        this.investigations = investigations;
        this.rules = rules;
        this.settings = settings;
        this.devices = devices;
        this.engine = engine;
        this.audit = audit;
    }

    public record Result(TransactionResponse transaction, boolean replayed) {
    }

    /**
     * Creates, scores and settles a transaction. A refused attempt (frozen account, insufficient funds)
     * is committed with status FAILED so it remains visible to the repeated-failure rule.
     */
    @Transactional
    public Result create(CreateTransactionRequest request, String idempotencyKey) {
        return createAt(request, idempotencyKey, Instant.now());
    }

    /** Explicit timestamp is for server-side demo seeding only; it is never accepted from clients. */
    @Transactional
    public Result createAt(CreateTransactionRequest request, String idempotencyKey, Instant now) {
        Account account = lock(request.accountNumber());
        String key = idempotencyKey == null || idempotencyKey.isBlank() ? null : idempotencyKey.trim();
        if (key != null && key.length() > 100) {
            throw ApiException.rule("INVALID_IDEMPOTENCY_KEY", "Idempotency-Key must be at most 100 characters");
        }
        String hash = hash(request);
        if (key != null) {
            Optional<Transaction> existing = transactions.findByIdempotencyKey(key);
            if (existing.isPresent()) {
                if (!existing.get().getRequestHash().equals(hash)) {
                    throw ApiException.conflict("IDEMPOTENCY_KEY_REUSED",
                            "This Idempotency-Key was already used with a different payload");
                }
                return new Result(response(existing.get()), true);
            }
        }
        if (!account.getCurrency().equals(request.currency())) {
            throw ApiException.rule("CURRENCY_MISMATCH", "Account currency is " + account.getCurrency());
        }

        Transaction t = new Transaction();
        t.setReference(References.next("TXN"));
        t.setAccount(account);
        t.setAmount(request.amount());
        t.setCurrency(request.currency());
        t.setType(request.type());
        t.setMerchant(request.merchant().trim());
        t.setCountry(request.country());
        t.setCity(request.city());
        t.setDeviceId(request.deviceId().trim());
        t.setDeviceInfo(request.deviceInfo());
        t.setOccurredAt(now);
        t.setIdempotencyKey(key);
        t.setRequestHash(hash);
        t.setCreatedBy(CurrentUser.username());

        String refusal = refusal(account, request);
        if (refusal != null) {
            t.setStatus(TransactionStatus.FAILED);
            t.setFailureReason(refusal);
            transactions.save(t);
            audit.record("TRANSACTION_REFUSED", "TRANSACTION", t.getReference(), refusal);
            return new Result(response(t), false);
        }

        FraudEngine.Evaluation evaluation = evaluate(account, request, now);
        FraudSettings thresholds = settings.findById(1).orElseThrow();
        t.setRiskScore(evaluation.score());
        t.getRuleHits().addAll(evaluation.hits());
        t.setStatus(evaluation.score() >= thresholds.getBlockThreshold() ? TransactionStatus.BLOCKED
                : evaluation.score() >= thresholds.getFlagThreshold() ? TransactionStatus.FLAGGED
                : TransactionStatus.APPROVED);
        if (t.getStatus() == TransactionStatus.APPROVED) {
            settle(account, t);
        } else if (t.getStatus() == TransactionStatus.FLAGGED && t.getType().isDebit()) {
            account.setHeldAmount(account.getHeldAmount().add(t.getAmount()));
        }
        transactions.save(t);
        audit.record("TRANSACTION_CREATED", "TRANSACTION", t.getReference(),
                "status=" + t.getStatus() + " score=" + t.getRiskScore());
        if (t.getStatus() != TransactionStatus.APPROVED) raiseAlert(t);
        refreshAccountRisk(account, now);
        return new Result(response(t), false);
    }

    /** All-or-nothing submission: any invalid or refused item rolls every item back. */
    @Transactional
    public List<TransactionResponse> createBatch(BatchRequest batch) {
        // Lock in a stable order so two overlapping batches cannot deadlock.
        batch.transactions().stream().map(CreateTransactionRequest::accountNumber).distinct().sorted()
                .forEach(this::lock);
        List<TransactionResponse> out = new ArrayList<>();
        for (CreateTransactionRequest item : batch.transactions()) {
            TransactionResponse result = createAt(item, null, Instant.now()).transaction();
            if (result.status() == TransactionStatus.FAILED) {
                throw ApiException.rule("BATCH_REJECTED", "Batch rolled back: " + result.failureReason()
                        + " on account " + item.accountNumber());
            }
            out.add(result);
        }
        return out;
    }

    private static String refusal(Account account, CreateTransactionRequest request) {
        if (account.getStatus() == AccountStatus.FROZEN) return "ACCOUNT_FROZEN";
        if (account.getStatus() == AccountStatus.CLOSED) return "ACCOUNT_CLOSED";
        if (request.type().isDebit() && request.amount().compareTo(account.availableBalance()) > 0) {
            return "INSUFFICIENT_FUNDS";
        }
        return null;
    }

    private FraudEngine.Evaluation evaluate(Account account, CreateTransactionRequest r, Instant now) {
        Long id = account.getId();
        RuleContext.History history = new RuleContext.History() {
            public long attemptsWithinSeconds(int s) {
                return transactions.countAttempts(id, now.minusSeconds(s));
            }

            public long failuresWithinSeconds(int s) {
                return transactions.countFailures(id, now.minusSeconds(s));
            }

            public BigDecimal debitTotalWithinSeconds(int s) {
                return transactions.sumDebits(id, now.minusSeconds(s), DEBITS);
            }

            public List<BigDecimal> recentApprovedAmounts() {
                return transactions.recentApprovedAmounts(id, PageRequest.of(0, 20));
            }

            public boolean hasApprovedInCountry(String country) {
                return transactions.hasApprovedInCountry(id, country);
            }

            public boolean isSuspiciousDevice(String deviceId) {
                return devices.existsById(deviceId);
            }
        };
        return engine.evaluate(new RuleContext(r.amount(), r.type(), r.currency(), r.country(),
                account.getHomeCountry(), r.deviceId().trim(), account.getSingleTxnLimit(), account.getDailyLimit(),
                history), rules.findAll());
    }

    private void raiseAlert(Transaction t) {
        FraudAlert alert = new FraudAlert();
        alert.setReference(References.next("ALT"));
        alert.setTransaction(t);
        alert.setAccount(t.getAccount());
        alert.setRiskScore(t.getRiskScore());
        String summary = t.getRuleHits().stream().map(RuleHit::explanation).collect(Collectors.joining("; "));
        alert.setSummary(summary.length() > 1000 ? summary.substring(0, 1000) : summary);
        alert.setCreatedAt(t.getOccurredAt());
        alerts.save(alert);
        audit.record("ALERT_RAISED", "ALERT", alert.getReference(), "transaction=" + t.getReference());
    }

    private static void settle(Account account, Transaction t) {
        account.setBalance(t.getType().isDebit()
                ? account.getBalance().subtract(t.getAmount())
                : account.getBalance().add(t.getAmount()));
    }

    void refreshAccountRisk(Account account, Instant now) {
        account.setRiskScore(transactions.maxOpenRisk(account.getId(), now.minus(ACCOUNT_RISK_WINDOW)));
    }

    @Transactional
    public TransactionResponse approve(String reference, String note) {
        return decide(reference, note, true);
    }

    @Transactional
    public TransactionResponse reject(String reference, String note) {
        return decide(reference, note, false);
    }

    private TransactionResponse decide(String reference, String note, boolean approve) {
        String number = transactions.findAccountNumber(reference)
                .orElseThrow(() -> ApiException.notFound("Transaction", reference));
        Account account = lock(number);
        Transaction t = require(reference);
        if (t.getStatus() != TransactionStatus.FLAGGED) {
            throw ApiException.conflict("INVALID_TRANSACTION_STATE",
                    "Only FLAGGED transactions can be decided; this one is " + t.getStatus());
        }
        Optional<FraudAlert> alert = alerts.findByTransactionId(t.getId());
        if (alert.map(a -> a.getStatus() == AlertStatus.INVESTIGATING).orElse(false)) {
            throw ApiException.conflict("INVESTIGATION_IN_PROGRESS",
                    "Record the decision on the investigation for this transaction");
        }
        if (approve && account.getStatus() != AccountStatus.ACTIVE) {
            throw ApiException.rule("ACCOUNT_FROZEN", "Cannot approve while the account is " + account.getStatus());
        }
        resolveHeld(account, t, approve, CurrentUser.username(), note);
        alert.ifPresent(a -> {
            a.setStatus(AlertStatus.RESOLVED);
            a.setResolvedAt(Instant.now());
        });
        refreshAccountRisk(account, Instant.now());
        audit.record(approve ? "TRANSACTION_APPROVED" : "TRANSACTION_REJECTED", "TRANSACTION", reference, note);
        return response(t);
    }

    /** Releases the hold on a FLAGGED transaction, moving funds only when approved. Caller holds the lock. */
    void resolveHeld(Account account, Transaction t, boolean approve, String actor, String note) {
        if (t.getType().isDebit()) {
            account.setHeldAmount(account.getHeldAmount().subtract(t.getAmount()));
        }
        if (approve) {
            settle(account, t);
            t.setCleared(true);
        }
        t.setStatus(approve ? TransactionStatus.APPROVED : TransactionStatus.REJECTED);
        t.setDecidedBy(actor);
        t.setDecidedAt(Instant.now());
        t.setDecisionNote(note);
        transactions.flush(); // the account risk query must see the new "cleared" value
    }

    @Transactional(readOnly = true)
    public TransactionResponse get(String reference) {
        return response(require(reference));
    }

    @Transactional(readOnly = true)
    public PageResponse<TransactionResponse> search(Filter f, int page, int size, String sort, String direction) {
        Specification<Transaction> spec = (root, q, cb) -> {
            List<Predicate> all = new ArrayList<>();
            if (f.query() != null && !f.query().isBlank()) {
                String like = "%" + f.query().trim().toLowerCase() + "%";
                all.add(cb.or(cb.like(cb.lower(root.get("reference")), like),
                        cb.like(cb.lower(root.get("merchant")), like),
                        cb.like(cb.lower(root.get("account").get("accountNumber")), like)));
            }
            if (f.accountNumber() != null) {
                all.add(cb.equal(root.get("account").get("accountNumber"), f.accountNumber()));
            }
            if (f.status() != null) all.add(cb.equal(root.get("status"), f.status()));
            if (f.type() != null) all.add(cb.equal(root.get("type"), f.type()));
            if (f.minRisk() != null) all.add(cb.greaterThanOrEqualTo(root.get("riskScore"), f.minRisk()));
            if (f.minAmount() != null) all.add(cb.greaterThanOrEqualTo(root.get("amount"), f.minAmount()));
            if (f.maxAmount() != null) all.add(cb.lessThanOrEqualTo(root.get("amount"), f.maxAmount()));
            if (f.from() != null) all.add(cb.greaterThanOrEqualTo(root.get("occurredAt"), f.from()));
            if (f.to() != null) all.add(cb.lessThanOrEqualTo(root.get("occurredAt"), f.to()));
            return cb.and(all.toArray(Predicate[]::new));
        };
        Sort order = Sort.by("asc".equalsIgnoreCase(direction) ? Sort.Direction.ASC : Sort.Direction.DESC,
                SORTABLE.contains(sort) ? sort : "occurredAt").and(Sort.by(Sort.Direction.DESC, "id"));
        return PageResponse.of(transactions.findAll(spec, Paging.of(page, size, order)), this::response);
    }

    public record Filter(String query, String accountNumber, TransactionStatus status, TransactionType type,
                         Integer minRisk, BigDecimal minAmount, BigDecimal maxAmount, Instant from, Instant to) {
    }

    private TransactionResponse response(Transaction t) {
        String alertReference = t.getStatus() == TransactionStatus.FAILED ? null
                : alerts.findByTransactionId(t.getId()).map(FraudAlert::getReference).orElse(null);
        return Mapper.transaction(t, alertReference);
    }

    private Account lock(String number) {
        return accounts.lockByAccountNumber(number).orElseThrow(() -> ApiException.notFound("Account", number));
    }

    private Transaction require(String reference) {
        return transactions.findByReference(reference)
                .orElseThrow(() -> ApiException.notFound("Transaction", reference));
    }

    private static String hash(CreateTransactionRequest r) {
        String canonical = String.join("|", r.accountNumber(), r.amount().stripTrailingZeros().toPlainString(),
                r.currency(), r.type().name(), r.merchant(), r.country(), String.valueOf(r.city()), r.deviceId(),
                String.valueOf(r.deviceInfo()));
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(canonical.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
