package com.sentinelx.service;

import com.sentinelx.entity.AuditLog;
import com.sentinelx.repository.AuditLogRepository;
import com.sentinelx.security.CurrentUser;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Joins the caller's transaction, so an audit row exists exactly when the audited change committed. */
@Service
public class AuditService {
    private final AuditLogRepository repository;

    public AuditService(AuditLogRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public void record(String action, String entityType, String entityId, String detail) {
        record(CurrentUser.username(), action, entityType, entityId, detail);
    }

    @Transactional
    public void record(String actor, String action, String entityType, String entityId, String detail) {
        AuditLog log = new AuditLog();
        log.setActor(cut(actor, 50));
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(cut(entityId, 80));
        log.setDetail(cut(detail, 1000));
        log.setCreatedAt(Instant.now());
        repository.save(log);
    }

    private static String cut(String value, int max) {
        return value == null || value.length() <= max ? value : value.substring(0, max);
    }
}
