package com.billbridge.service;

import com.billbridge.audit.AuditService;
import com.billbridge.dto.UpdateProfileRequest;
import com.billbridge.dto.UserResponse;
import com.billbridge.entity.ApplicantProfile;
import com.billbridge.entity.DonorProfile;
import com.billbridge.entity.Region;
import com.billbridge.entity.User;
import com.billbridge.exception.ApiException;
import com.billbridge.mapper.UserMapper;
import com.billbridge.repository.ApplicantProfileRepository;
import com.billbridge.repository.DonorProfileRepository;
import com.billbridge.repository.RegionRepository;
import com.billbridge.repository.UserRepository;
import com.billbridge.util.ClientInfo;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository users;
    private final RegionRepository regions;
    private final ApplicantProfileRepository applicantProfiles;
    private final DonorProfileRepository donorProfiles;
    private final UserMapper mapper;
    private final AuditService audit;

    @Transactional(readOnly = true)
    public UserResponse getMe(UUID userId) {
        return toResponse(load(userId));
    }

    @Transactional
    public UserResponse updateMe(UUID userId, UpdateProfileRequest req, ClientInfo client) {
        User user = load(userId);
        if (req.displayName() != null) {
            user.setDisplayName(req.displayName().trim());
        }
        if (req.regionId() != null) {
            Region region = regions.findByIdAndActiveTrue(req.regionId())
                    .orElseThrow(() -> ApiException.badRequest("INVALID_REGION", "Unknown region"));
            if (!region.getCountryCode().equalsIgnoreCase(user.getCountryCode())) {
                throw ApiException.badRequest("REGION_COUNTRY_MISMATCH", "Region does not belong to your country");
            }
            user.setRegion(region);
        }
        if (req.anonymousByDefault() != null) {
            DonorProfile p = donorProfiles.findById(userId)
                    .orElseThrow(() -> ApiException.badRequest("NOT_A_DONOR", "Only donors have this setting"));
            p.setAnonymousByDefault(req.anonymousByDefault());
        }
        if (req.shareStoryConsent() != null || req.publicRegionVisible() != null) {
            ApplicantProfile p = applicantProfiles.findById(userId)
                    .orElseThrow(() -> ApiException.badRequest("NOT_AN_APPLICANT", "Only applicants have these settings"));
            if (req.shareStoryConsent() != null) p.setShareStoryConsent(req.shareStoryConsent());
            if (req.publicRegionVisible() != null) p.setPublicRegionVisible(req.publicRegionVisible());
        }
        audit.record(userId, "PROFILE_UPDATED", "USER", userId.toString(), Map.of(), client.ip());
        return toResponse(user);
    }

    private User load(UUID userId) {
        return users.findWithDetailsById(userId)
                .orElseThrow(() -> ApiException.notFound("USER_NOT_FOUND", "User not found"));
    }

    private UserResponse toResponse(User user) {
        Boolean anon = donorProfiles.findById(user.getId()).map(DonorProfile::isAnonymousByDefault).orElse(null);
        ApplicantProfile ap = applicantProfiles.findById(user.getId()).orElse(null);
        return mapper.toResponse(user, anon,
                ap == null ? null : ap.isShareStoryConsent(),
                ap == null ? null : ap.isPublicRegionVisible());
    }
}

