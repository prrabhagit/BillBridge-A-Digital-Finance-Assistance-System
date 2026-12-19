package com.billbridge.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** The applicant's claim about who must be paid. An admin verifies it; an uploaded QR code is never used as the target. */
public record PaymentDestinationInput(
        @NotBlank @Size(max = 160) String billerName,
        @NotBlank @Size(min = 3, max = 100) String accountReference) {}
