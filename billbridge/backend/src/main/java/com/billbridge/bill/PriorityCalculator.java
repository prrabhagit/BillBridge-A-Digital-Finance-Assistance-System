package com.billbridge.bill;

import com.billbridge.entity.PaymentDestinationType;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Discovery ranking: urgency, verification strength, funding progress and waiting time.
 * Deliberately has NO input that anyone can pay for: applicants cannot buy visibility, and the
 * payment-route term reflects how strongly the payee was verified, which only an admin decides.
 */
public final class PriorityCalculator {

    public static final double W_URGENCY = 0.45;
    public static final double W_VERIFICATION = 0.25;
    public static final double W_PROGRESS = 0.20;
    public static final double W_WAIT = 0.10;

    private PriorityCalculator() {}

    public static BigDecimal score(LocalDate today, LocalDate dueDate, PaymentDestinationType payeeType,
                                   BigDecimal requested, BigDecimal funded, Instant createdAt, Instant now) {
        double total = W_URGENCY * urgency(today, dueDate)
                + W_VERIFICATION * verification(payeeType)
                + W_PROGRESS * progress(requested, funded)
                + W_WAIT * wait(createdAt, now);
        return BigDecimal.valueOf(Math.max(0, Math.min(1, total))).setScale(5, RoundingMode.HALF_UP);
    }

    /** 1.0 when due or overdue, decaying smoothly: ~0.5 at 10 days out, ~0.1 at 32 days out. */
    static double urgency(LocalDate today, LocalDate dueDate) {
        long days = ChronoUnit.DAYS.between(today, dueDate);
        return days <= 0 ? 1.0 : Math.exp(-days / 14.0);
    }

    /** Direct payment through the biller's own integration is the strongest verification. */
    static double verification(PaymentDestinationType type) {
        return switch (type) {
            case BILLER_API -> 1.0;
            case BILLER_ACCOUNT_VERIFIED -> 0.8;
            case PLATFORM_ESCROW_PAYOUT -> 0.6;
        };
    }

    /** Favours finishing bills that donors have already started funding. */
    static double progress(BigDecimal requested, BigDecimal funded) {
        if (requested == null || requested.signum() <= 0 || funded == null) return 0;
        return Math.max(0, Math.min(1, funded.divide(requested, 6, RoundingMode.HALF_UP).doubleValue()));
    }

    /** Linear over 30 days so older bills are not starved. */
    static double wait(Instant createdAt, Instant now) {
        return Math.max(0, Math.min(1, ChronoUnit.DAYS.between(createdAt, now) / 30.0));
    }
}
