package com.billbridge.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CategoryRequest(
        @NotBlank @Pattern(regexp = "^[A-Z][A-Z0-9_]{1,39}$", message = "UPPER_SNAKE_CASE, max 40 characters") String code,
        @NotBlank @Size(max = 80) String name) {}
