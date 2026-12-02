package com.billbridge.service;

import com.billbridge.audit.AuditService;
import com.billbridge.config.AppProperties;
import com.billbridge.dto.AuthResponse;
import com.billbridge.dto.LoginRequest;
import com.billbridge.dto.RegisterRequest;
import com.billbridge.dto.UserResponse;
import com.billbridge.entity.ApplicantProfile;
import com.billbridge.entity.DonorProfile;
import com.billbridge.entity.Region;
import com.billbridge.entity.Role;
import com.billbridge.entity.RoleName;
import com.billbridge.entity.User;
import com.billbridge.entity.UserStatus;
import com.billbridge.exception.ApiException;
import com.billbridge.mapper.UserMapper;
import com.billbridge.repository.ApplicantProfileRepository;
import com.billbridge.repository.DonorProfileRepository;
import com.billbridge.repository.RegionRepository;
import com.billbridge.repository.RoleRepository;
import com.billbridge.repository.UserRepository;
import com.billbridge.security.JwtService;
import com.billbridge.util.ClientInfo;
import com.billbridge.util.CountryCurrency;
import com.billbridge.validation.PasswordPolicy;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository users;
    private final RoleRepository roles;
    private final RegionRepository regions;
    private final ApplicantProfileRepository applicantProfiles;
    private final DonorProfileRepository donorProfiles;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final RefreshTokenService refreshTokens;
    private final EmailVerificationService emailVerification;
    private final LoginAttemptService loginAttempts;
    private final AuditService audit;
    private final UserMapper mapper;
    private final AppProperties props;

    /** Compared against when the email is unknown, so response time does not reveal which emails exist. */
    private String dummyHash;

    @Transactional
    public UserResponse register(RegisterRequest req, ClientInfo client) {
        PasswordPolicy.validate(req.password());
        if (req.roles().contains(RoleName.ADMIN)) {
            throw ApiException.badRequest("ROLE_NOT_ALLOWED", "This role cannot be self-assigned");
        }
        String email = req.email().trim().toLowerCase(Locale.ROOT);
        String country = req.countryCode().toUpperCase(Locale.ROOT);
        String currency = CountryCurrency.currencyFor(country)
                .orElseThrow(() -> ApiException.badRequest("UNSUPPORTED_COUNTRY", "Unsupported country code"));
        if (users.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflict("EMAIL_TAKEN", "An account with this email already exists");
        }
        Region region = resolveRegion(req.regionId(), country);

        Set<Role> roleEntities = new HashSet<>(roles.findByNameIn(req.roles()));
        if (roleEntities.size() != req.roles().size()) {
            throw new IllegalStateException("Role table is missing expected rows");
        }

        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(encoder.encode(req.password()));
        user.setDisplayName(req.displayName().trim());
        user.setCountryCode(country);
        user.setCurrencyCode(currency);
        user.setRegion(region);
        user.setRoles(roleEntities);
        users.save(user);

        if (req.roles().contains(RoleName.APPLICANT)) {
            applicantProfiles.save(new ApplicantProfile(user.getId()));
        }
        if (req.roles().contains(RoleName.DONOR)) {
            donorProfiles.save(new DonorProfile(user.getId()));
        }
        emailVerification.issueAndSend(user);
        audit.record(user.getId(), "USER_REGISTERED", "USER", user.getId().toString(),
                Map.of("roles", req.roles().stream().map(Enum::name).sorted().toList(),
                        "country", country, "currency", currency), client.ip());
        return mapper.toResponse(user);
    }

    @Transactional
    public AuthResponse login(LoginRequest req, ClientInfo client) {
        String email = req.email().trim().toLowerCase(Locale.ROOT);
        User user = users.findWithDetailsByEmailIgnoreCase(email).orElse(null);
        if (user == null) {
            encoder.matches(req.password(), dummyHash());
            throw invalidCredentials();
        }
        Instant now = Instant.now();
        if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(now)) {
            // Same response as a wrong password, so lock state is not an oracle for attackers.
            throw invalidCredentials();
        }
        if (!encoder.matches(req.password(), user.getPasswordHash())) {
            loginAttempts.recordFailure(user.getId(), client);
            throw invalidCredentials();
        }
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw ApiException.forbidden("ACCOUNT_SUSPENDED", "This account is suspended");
        }
        if (props.auth().requireEmailVerification() && !user.isEmailVerified()) {
            throw ApiException.forbidden("EMAIL_NOT_VERIFIED", "Please verify your email address before signing in");
        }
        if (user.getFailedLoginAttempts() > 0 || user.getLockedUntil() != null) {
            user.setFailedLoginAttempts(0);
            user.setLockedUntil(null);
        }
        audit.record(user.getId(), "LOGIN_SUCCESS", "USER", user.getId().toString(), Map.of(), client.ip());
        return buildAuth(user, refreshTokens.startSession(user, client));
    }

    @Transactional
    public AuthResponse refresh(String rawRefreshToken, ClientInfo client) {
        RefreshTokenService.Rotation rotation = refreshTokens.rotate(rawRefreshToken, client);
        return buildAuth(rotation.user(), rotation.newRawToken());
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        refreshTokens.revokeSession(rawRefreshToken);
    }

    private AuthResponse buildAuth(User user, String rawRefreshToken) {
        List<String> roleNames = user.getRoles().stream().map(r -> r.getName().name()).sorted().collect(Collectors.toList());
        return new AuthResponse(jwt.generateAccessToken(user.getId(), roleNames), rawRefreshToken, "Bearer",
                jwt.accessTtlSeconds(), mapper.toResponse(user));
    }

    private Region resolveRegion(UUID regionId, String country) {
        if (regionId == null) {
            return null;
        }
        Region region = regions.findByIdAndActiveTrue(regionId)
                .orElseThrow(() -> ApiException.badRequest("INVALID_REGION", "Unknown region"));
        if (!region.getCountryCode().equalsIgnoreCase(country)) {
            throw ApiException.badRequest("REGION_COUNTRY_MISMATCH", "Region does not belong to the selected country");
        }
        return region;
    }

    private String dummyHash() {
        if (dummyHash == null) {
            dummyHash = encoder.encode("billbridge-timing-equalizer");
        }
        return dummyHash;
    }

    private static ApiException invalidCredentials() {
        return ApiException.unauthorized("INVALID_CREDENTIALS", "Invalid email or password");
    }
}
