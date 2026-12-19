package com.billbridge.dto;

import com.billbridge.entity.BillStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record BillSummaryResponse(UUID id, BillStatus status, String title, String categoryName, BigDecimal amountRequested,
                                  BigDecimal amountFunded, String currency, LocalDate dueDate, Instant createdAt) {}
