package com.billbridge.dto;

import com.billbridge.entity.BillStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record AdminBillSummaryResponse(UUID id, BillStatus status, String title, String categoryName, BigDecimal amountRequested,
                                       String currency, LocalDate dueDate, Instant createdAt, UUID applicantId,
                                       String applicantDisplayName) {}
