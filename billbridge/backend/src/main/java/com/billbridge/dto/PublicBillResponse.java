package com.billbridge.dto;

import com.billbridge.entity.BillStatus;
import com.billbridge.entity.PaymentDestinationType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * What any visitor may see. Deliberately excludes: applicant identity, documents, account references,
 * exact address. The story appears only with the applicant's consent; region only if they allow it.
 */
public record PublicBillResponse(UUID id, BillStatus status, String title, CategoryResponse category,
                                 BigDecimal amountRequested, BigDecimal amountFunded, BigDecimal remaining, int fundedPercent,
                                 String currency, LocalDate dueDate, long daysLeft, String regionName, String story,
                                 Payee payee) {
    /** Transparency about where the money goes and how, including the disclosure text for non-direct routes. */
    public record Payee(String billerName, PaymentDestinationType type, String disclosureText) {}
}
