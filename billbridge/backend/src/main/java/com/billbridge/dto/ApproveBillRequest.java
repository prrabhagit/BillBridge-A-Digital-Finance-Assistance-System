package com.billbridge.dto;

import jakarta.validation.constraints.Size;

/** acknowledgeFlags must be true when the automated checks raised MEDIUM or HIGH flags: approval is a conscious decision. */
public record ApproveBillRequest(@Size(max = 1000) String notes, boolean acknowledgeFlags) {}

