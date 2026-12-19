package com.billbridge.dto;

import jakarta.validation.constraints.Size;

public record UpdateCategoryRequest(@Size(min = 1, max = 80) String name, Boolean active) {}
