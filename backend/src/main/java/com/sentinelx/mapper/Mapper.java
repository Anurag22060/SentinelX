package com.sentinelx.mapper;

import com.sentinelx.dto.AccountDtos.AccountResponse;
import com.sentinelx.dto.AuthDtos.UserResponse;
import com.sentinelx.dto.CommonDtos.AuditResponse;
import com.sentinelx.dto.FraudDtos.*;
import com.sentinelx.dto.TransactionDtos.*;
import com.sentinelx.entity.*;

public final class Mapper {
    private Mapper() {
    }

    public static UserResponse user(User u) {
        return new UserResponse(u.getId(), u.getUsername(), u.getFullName(), u.getRole(), u.isEnabled(), u.getCreatedAt(), u.getEmail());
    }

    public static AccountResponse account(Account a) {
        return new AccountResponse(a.getAccountNumber(), a.getHolderName(), a.getCurrency(), a.getBalance(),
                a.getHeldAmount(), a.availableBalance(), a.getSingleTxnLimit(), a.getDailyLimit(), a.getHomeCountry(),
                a.getStatus(), a.getStatusReason(), a.getRiskScore(), RiskLevel.of(a.getRiskScore()), a.getCreatedAt());
    }

    public static TransactionResponse transaction(Transaction t, String alertReference) {
        return new TransactionResponse(t.getReference(), t.getAccount().getAccountNumber(),
                t.getAccount().getHolderName(), t.getAmount(), t.getCurrency(), t.getType(), t.getMerchant(),
                t.getCountry(), t.getCity(), t.getDeviceId(), t.getDeviceInfo(), t.getOccurredAt(), t.getStatus(),
                t.getFailureReason(), t.getRiskScore(), RiskLevel.of(t.getRiskScore()),
                t.getRuleHits().stream()
                        .map(h -> new RuleHitResponse(h.ruleCode(), h.ruleName(), h.score(), h.explanation())).toList(),
                alertReference, t.getCreatedBy(), t.getDecidedBy(), t.getDecidedAt(), t.getDecisionNote());
    }

    public static RuleResponse rule(FraudRule r) {
        return new RuleResponse(r.getCode(), r.getName(), r.getDescription(), r.isEnabled(), r.getWeight(),
                r.getThreshold(), r.getWindowSeconds());
    }

    public static DeviceResponse device(SuspiciousDevice d) {
        return new DeviceResponse(d.getDeviceId(), d.getReason(), d.getAddedBy(), d.getCreatedAt());
    }

    public static AlertResponse alert(FraudAlert a, String investigationReference) {
        Transaction t = a.getTransaction();
        return new AlertResponse(a.getReference(), t.getReference(), a.getAccount().getAccountNumber(),
                a.getAccount().getHolderName(), t.getAmount(), t.getCurrency(), a.getRiskScore(),
                RiskLevel.of(a.getRiskScore()), a.getStatus(), a.getSummary(), t.getStatus(),
                investigationReference, a.getCreatedAt());
    }

    public static AuditResponse audit(AuditLog l) {
        return new AuditResponse(l.getId(), l.getActor(), l.getAction(), l.getEntityType(), l.getEntityId(),
                l.getDetail(), l.getCreatedAt());
    }
}
