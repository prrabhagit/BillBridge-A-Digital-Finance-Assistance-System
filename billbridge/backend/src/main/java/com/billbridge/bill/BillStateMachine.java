package com.billbridge.bill;

import com.billbridge.entity.BillStatus;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * The single definition of legal bill status changes. Bill.transitionTo() is the only way to change a status,
 * and it consults this table, so an illegal jump (e.g. REJECTED -> PAID) cannot happen from any code path.
 */
public final class BillStateMachine {

    private static final Map<BillStatus, Set<BillStatus>> ALLOWED = new EnumMap<>(BillStatus.class);

    static {
        for (BillStatus s : BillStatus.values()) {
            ALLOWED.put(s, EnumSet.noneOf(BillStatus.class));
        }
        allow(BillStatus.PENDING_VERIFICATION, BillStatus.APPROVED, BillStatus.REJECTED, BillStatus.CANCELLED);
        allow(BillStatus.APPROVED, BillStatus.PARTIALLY_FUNDED, BillStatus.FULLY_FUNDED, BillStatus.EXPIRED, BillStatus.CANCELLED);
        // A refund can take a partially funded bill back to APPROVED (nothing left funded).
        allow(BillStatus.PARTIALLY_FUNDED, BillStatus.FULLY_FUNDED, BillStatus.APPROVED, BillStatus.EXPIRED);
        allow(BillStatus.FULLY_FUNDED, BillStatus.PAYMENT_PROCESSING);
        // A failed biller payout returns the bill to FULLY_FUNDED so the payout can be retried.
        allow(BillStatus.PAYMENT_PROCESSING, BillStatus.PAID, BillStatus.FULLY_FUNDED);
        // REJECTED, PAID, EXPIRED, CANCELLED are terminal.
    }

    private BillStateMachine() {}

    private static void allow(BillStatus from, BillStatus... to) {
        ALLOWED.get(from).addAll(Set.of(to));
    }

    public static boolean canTransition(BillStatus from, BillStatus to) {
        return ALLOWED.get(from).contains(to);
    }

    public static Set<BillStatus> allowedFrom(BillStatus from) {
        return EnumSet.copyOf(ALLOWED.get(from).isEmpty() ? EnumSet.noneOf(BillStatus.class) : ALLOWED.get(from));
    }

    public static boolean isTerminal(BillStatus s) {
        return ALLOWED.get(s).isEmpty();
    }
}
