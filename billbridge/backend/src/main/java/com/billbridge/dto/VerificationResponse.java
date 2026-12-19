package com.billbridge.dto;

import com.billbridge.entity.VerificationDecision;
import java.time.Instant;

public record VerificationResponse(VerificationDecision decision, String notes, Instant decidedAt) {}
