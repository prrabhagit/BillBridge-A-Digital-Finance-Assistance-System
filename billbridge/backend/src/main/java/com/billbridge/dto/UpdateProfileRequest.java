package com.billbridge.dto;

import jakarta.validation.constraints.Size;
import java.util.UUID;

/** All fields optional (PATCH semantics). Country/currency cannot be changed here. */
public record UpdateProfileRequest(
        @Size(min = 2, max = 80) String displayName,
        UUID regionId,
        Boolean anonymousByDefault,
        Boolean shareStoryConsent,
        Boolean publicRegionVisible) {}
