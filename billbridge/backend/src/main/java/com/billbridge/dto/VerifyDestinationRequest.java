package com.billbridge.dto;

import com.billbridge.entity.PaymentDestinationType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record VerifyDestinationRequest(@NotNull PaymentDestinationType type,
                                       @NotBlank @Size(max = 1000) String disclosureText) {}
