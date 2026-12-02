package com.billbridge.service;

public package com.billbridge.service;

import com.billbridge.audit.AuditService;
import com.billbridge.config.AppProperties;
import com.billbridge.entity.EmailVerificationToken;
import com.billbridge.entity.User;
import com.billbridge.exception.ApiException;
import com.billbridge.notification.EmailVerificationSender;
import com.billbridge.repository.EmailVerificationTokenRepository;
import com.billbridge.security.TokenHasher;
import com.billbridge.util.ClientInfo;
import java.time.Instant;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class EmailVerificationService {

    private final EmailVerificationTokenRepository tokens;
    private final EmailVerificationSender sender;
    private final AppProperties props;
    private final AuditService audit;

    @Transactional
    public void issueAndSend(User user) {
        String raw = TokenHasher.randomToken();
        EmailVerificationToken t = new EmailVerificationToken();
        t.setUser(user);
        t.setTokenHash(TokenHasher.sha256Hex(raw));
        t.setExpiresAt(Instant.now().plus(props.auth().emailTokenTtl()));
        tokens.save(t);
        sender.send(user.getEmail(), user.getDisplayName(), raw);
    }

    @Transactional
    public void verify(String rawToken, ClientInfo client) {
        EmailVerificationToken t = tokens.findByTokenHash(TokenHasher.sha256Hex(rawToken))
                .orElseThrow(() -> ApiException.badRequest("INVALID_TOKEN", "This verification link is invalid"));
        if (t.getUsedAt() != null || t.getExpiresAt().isBefore(Instant.now())) {
            throw ApiException.badRequest("INVALID_TOKEN", "This verification link is invalid or has expired");
        }
        t.setUsedAt(Instant.now());
        User user = t.getUser();
        user.setEmailVerified(true);
        audit.record(user.getId(), "EMAIL_VERIFIED", "USER", user.getId().toString(), Map.of(), client.ip());
    }
}
 {
    
}
