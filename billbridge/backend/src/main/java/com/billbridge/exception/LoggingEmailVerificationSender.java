package com.billbridge.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * DEVELOPMENT ONLY: writes the verification token to the log instead of sending an email.
 * Disabled under the "prod" profile on purpose: tokens must never be logged in production, so a prod
 * deployment will not start until a real sender exists. This is a placeholder, not an email integration.
 */
@Component
@Profile("!prod")
public class LoggingEmailVerificationSender implements EmailVerificationSender {

    private static final Logger log = LoggerFactory.getLogger(LoggingEmailVerificationSender.class);

    @Override
    public void send(String toEmail, String displayName, String rawToken) {
        log.info("[DEV EMAIL] To: {} | Verify your BillBridge account with token: {}", toEmail, rawToken);
    }
}

