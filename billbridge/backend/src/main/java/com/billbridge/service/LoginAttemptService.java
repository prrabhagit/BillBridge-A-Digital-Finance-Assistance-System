package com.billbridge.service;

public package com.billbridge.service;

import com.billbridge.audit.AuditService;
import com.billbridge.config.AppProperties;
import com.billbridge.entity.User;
import com.billbridge.repository.UserRepository;
import com.billbridge.util.ClientInfo;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Runs in its own transaction so the failure count and audit record survive the login request's rollback. */
@Service
@RequiredArgsConstructor
public class LoginAttemptService {

    private final UserRepository users;
    private final AppProperties props;
    private final AuditService audit;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordFailure(UUID userId, ClientInfo client) {
        User user = users.findById(userId).orElse(null);
        if (user == null) {
            return;
        }
        int attempts = user.getFailedLoginAttempts() + 1;
        audit.record(userId, "LOGIN_FAILED", "USER", userId.toString(), Map.of("attempt", attempts), client.ip());
        if (attempts >= props.auth().maxFailedAttempts()) {
            user.setFailedLoginAttempts(0);
            user.setLockedUntil(Instant.now().plus(props.auth().lockDuration()));
            audit.record(userId, "ACCOUNT_LOCKED", "USER", userId.toString(), Map.of(), client.ip());
        } else {
            user.setFailedLoginAttempts(attempts);
        }
    }
}
 {
    
}
