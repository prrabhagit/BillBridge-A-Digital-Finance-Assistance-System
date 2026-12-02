package com.billbridge.notification;

/** Delivery channel for verification emails. The SMTP implementation lands with the notification module (Stage 6). */
public interface EmailVerificationSender {
    void send(String toEmail, String displayName, String rawToken);
}
