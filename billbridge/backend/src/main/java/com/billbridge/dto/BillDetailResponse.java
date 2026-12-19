package com.billbridge.dto;

import com.billbridge.entity.BillStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Owner / admin view. Never served to the public. */
public record BillDetailResponse(UUID id, BillStatus status, CategoryResponse category, String title, String description,
                                 BigDecimal amountRequested, BigDecimal amountFunded, BigDecimal remaining, String currency,
                                 LocalDate dueDate, boolean storyPublic, RegionResponse region, DestinationResponse destination,
                                 List<DocumentResponse> documents, List<VerificationResponse> verifications, Instant createdAt) {}
