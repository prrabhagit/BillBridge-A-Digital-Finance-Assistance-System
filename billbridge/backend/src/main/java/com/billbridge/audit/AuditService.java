package com.billbridge.audit;

import com.billbridge.entity.AuditLog;
import com.billbridge.repository.AuditLogRepository;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Writes inside the caller's transaction, so an audit record exists if and only if the audited change committed.
 * Callers that audit a *failure* must run in their own REQUIRES_NEW transaction (see LoginAttemptService).
 * Never put secrets, tokens or full ID numbers in details.
 */
@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository repository;

    @Transactional(propagation = Propagation.REQUIRED)
    public void record(UUID actorId, String action, String entityType, String entityId,
                       Map<String, Object> details, String ip) {
        AuditLog log = new AuditLog();
        log.setActorId(actorId);
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setDetails(details);
        log.setIp(ip);
        repository.save(log);
    }
}
