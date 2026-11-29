package com.billbridge.dto;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

/** Preference fields are null unless the user has the matching profile. Never contains hashes or ID data. */
public record UserResponse(UUID id, String email, String displayName, String countryCode, String currencyCode,
                           RegionResponse region, Set<String> roles, boolean emailVerified, String identityStatus,
                           Boolean anonymousByDefault, Boolean shareStoryConsent, Boolean publicRegionVisible,
                           Instant createdAt) {}
