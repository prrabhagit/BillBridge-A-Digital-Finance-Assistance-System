package com.billbridge.dto;

import java.time.Instant;

public record SignedUrlResponse(String url, Instant expiresAt) {}

