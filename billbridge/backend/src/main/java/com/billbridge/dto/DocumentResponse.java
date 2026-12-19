package com.billbridge.dto;

import com.billbridge.entity.DocumentKind;
import java.time.Instant;
import java.util.UUID;

public record DocumentResponse(UUID id, DocumentKind kind, String contentType, long sizeBytes, Instant uploadedAt) {}

