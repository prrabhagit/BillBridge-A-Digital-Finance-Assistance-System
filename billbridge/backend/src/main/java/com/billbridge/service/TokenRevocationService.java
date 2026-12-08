package com.billbridge.service;

import com.billbridge.audit.AuditService;
import com.billbridge.repository.RefreshTokenRepository;
import com.billbridge.util.ClientInfo;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TokenRevocationService {

    private final RefreshTokenRepository tokens;
    private final AuditService audit;

    /** Separate transaction: the revocation must commit even though the refresh request itself fails with 401. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void revokeFamilyAfterReuse(UUID familyId, UUID userId, ClientInfo client) {
        int revoked = tokens.revokeFamily(familyId, Instant.now());
        audit.record(userId, "REFRESH_TOKEN_REUSE_DETECTED", "USER", userId.toString(),
                Map.of("revokedTokens", revoked), client.ip());
    }
}
