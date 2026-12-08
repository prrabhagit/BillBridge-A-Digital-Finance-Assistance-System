package com.billbridge.service;

public package com.billbridge.service;

import com.billbridge.config.AppProperties;
import com.billbridge.entity.RefreshToken;
import com.billbridge.entity.User;
import com.billbridge.entity.UserStatus;
import com.billbridge.exception.ApiException;
import com.billbridge.repository.RefreshTokenRepository;
import com.billbridge.security.TokenHasher;
import com.billbridge.util.ClientInfo;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Rotating refresh tokens with reuse detection. Each login starts a "family"; every refresh revokes the
 * presented token and issues a successor in the same family. Presenting an already-revoked token means it
 * was stolen or replayed, so the whole family is revoked and the real user must log in again.
 */
@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    private final RefreshTokenRepository repository;
    private final AppProperties props;
    private final TokenRevocationService revocation;

    public record Rotation(User user, String newRawToken) {}

    @Transactional
    public String startSession(User user, ClientInfo client) {
        return issue(user, UUID.randomUUID(), client);
    }

    @Transactional
    public Rotation rotate(String rawToken, ClientInfo client) {
        RefreshToken token = repository.findByTokenHash(TokenHasher.sha256Hex(rawToken))
                .orElseThrow(() -> ApiException.unauthorized("INVALID_REFRESH_TOKEN", "Invalid refresh token"));
        User user = token.getUser();

        // Atomic compare-and-set: of two concurrent requests with the same token, exactly one wins.
        if (token.getRevokedAt() != null || repository.revokeIfActive(token.getId(), Instant.now()) == 0) {
            revocation.revokeFamilyAfterReuse(token.getFamilyId(), user.getId(), client);
            throw ApiException.unauthorized("REFRESH_TOKEN_REUSED", "Session is no longer valid. Please sign in again.");
        }
        if (token.getExpiresAt().isBefore(Instant.now())) {
            throw ApiException.unauthorized("REFRESH_TOKEN_EXPIRED", "Session expired. Please sign in again.");
        }
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw ApiException.forbidden("ACCOUNT_SUSPENDED", "This account is suspended");
        }
        return new Rotation(user, issue(user, token.getFamilyId(), client));
    }

    @Transactional
    public void revokeSession(String rawToken) {
        repository.findByTokenHash(TokenHasher.sha256Hex(rawToken))
                .ifPresent(t -> repository.revokeFamily(t.getFamilyId(), Instant.now()));
    }

    private String issue(User user, UUID familyId, ClientInfo client) {
        String raw = TokenHasher.randomToken();
        RefreshToken t = new RefreshToken();
        t.setUser(user);
        t.setFamilyId(familyId);
        t.setTokenHash(TokenHasher.sha256Hex(raw));
        t.setUserAgent(client.userAgent());
        t.setExpiresAt(Instant.now().plus(props.jwt().refreshTtl()));
        repository.save(t);
        return raw;
    }
}
 {
    
}
