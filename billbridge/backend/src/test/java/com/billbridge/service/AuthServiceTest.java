package com.billbridge.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.billbridge.audit.AuditService;
import com.billbridge.config.AppProperties;
import com.billbridge.dto.LoginRequest;
import com.billbridge.dto.RegisterRequest;
import com.billbridge.entity.Region;
import com.billbridge.entity.Role;
import com.billbridge.entity.RoleName;
import com.billbridge.entity.User;
import com.billbridge.exception.ApiException;
import com.billbridge.mapper.UserMapper;
import com.billbridge.repository.ApplicantProfileRepository;
import com.billbridge.repository.DonorProfileRepository;
import com.billbridge.repository.RegionRepository;
import com.billbridge.repository.RoleRepository;
import com.billbridge.repository.UserRepository;
import com.billbridge.security.JwtService;
import com.billbridge.util.ClientInfo;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AuthServiceTest {

    private static final ClientInfo CLIENT = new ClientInfo("127.0.0.1", "JUnit");
    private static final String PASSWORD = "correct-horse-battery";

    @Mock UserRepository users;
    @Mock RoleRepository roles;
    @Mock RegionRepository regions;
    @Mock ApplicantProfileRepository applicantProfiles;
    @Mock DonorProfileRepository donorProfiles;
    @Mock RefreshTokenService refreshTokens;
    @Mock EmailVerificationService emailVerification;
    @Mock LoginAttemptService loginAttempts;
    @Mock AuditService audit;

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4); // low cost: unit tests only
    private AuthService service;

    @BeforeEach
    void setUp() {
        AppProperties props = new AppProperties(
                new AppProperties.Jwt("unit-test-secret-unit-test-secret-1234567890", Duration.ofMinutes(15), Duration.ofDays(14), "billbridge"),
                new AppProperties.Auth(false, 5, Duration.ofMinutes(15), Duration.ofHours(24)),
                null, null, null, null, null);
        // Argument order mirrors the field order in AuthService (Lombok @RequiredArgsConstructor).
        service = new AuthService(users, roles, regions, applicantProfiles, donorProfiles, encoder,
                new JwtService(props), refreshTokens, emailVerification, loginAttempts, audit, new UserMapper(), props);
        when(users.existsByEmailIgnoreCase(any())).thenReturn(false);
        when(roles.findByNameIn(any())).thenAnswer(inv -> {
            Set<RoleName> wanted = Set.copyOf(inv.getArgument(0));
            return wanted.stream().map(n -> { Role r = new Role(); r.setName(n); return r; }).toList();
        });
        when(users.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(UUID.randomUUID());
            return u;
        });
    }

    private RegisterRequest request(String country, UUID regionId, Set<RoleName> roleSet) {
        return new RegisterRequest("Person@Example.com ", PASSWORD, "Person", country, regionId, roleSet);
    }

    @Test
    void registrationNeverAllowsSelfAssignedAdmin() {
        assertThatThrownBy(() -> service.register(request("NP", null, Set.of(RoleName.ADMIN)), CLIENT))
                .isInstanceOf(ApiException.class).hasMessageContaining("cannot be self-assigned");
        verify(users, never()).save(any());
    }

    @Test
    void currencyFollowsTheUsersCountry() {
        service.register(request("np", null, Set.of(RoleName.DONOR)), CLIENT);
        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(users, atLeastOnce()).save(saved.capture());
        User user = saved.getAllValues().get(0);
        assertThat(user.getCountryCode()).isEqualTo("NP");
        assertThat(user.getCurrencyCode()).isEqualTo("NPR");
        assertThat(user.getEmail()).isEqualTo("person@example.com");
        assertThat(user.getPasswordHash()).isNotEqualTo(PASSWORD).startsWith("$2");
    }

    @Test
    void rejectsUnknownCountry() {
        assertThatThrownBy(() -> service.register(request("ZZ", null, Set.of(RoleName.DONOR)), CLIENT))
                .isInstanceOf(ApiException.class).hasMessageContaining("Unsupported country");
    }

    @Test
    void rejectsRegionBelongingToAnotherCountry() {
        UUID regionId = UUID.randomUUID();
        Region indian = new Region();
        indian.setCountryCode("IN");
        when(regions.findByIdAndActiveTrue(regionId)).thenReturn(Optional.of(indian));
        assertThatThrownBy(() -> service.register(request("NP", regionId, Set.of(RoleName.DONOR)), CLIENT))
                .isInstanceOf(ApiException.class).hasMessageContaining("does not belong");
    }

    @Test
    void rejectsPasswordLongerThanBcryptCanHonour() {
        RegisterRequest req = new RegisterRequest("a@b.com", "x".repeat(73), "Name", "NP", null, Set.of(RoleName.DONOR));
        assertThatThrownBy(() -> service.register(req, CLIENT)).isInstanceOf(ApiException.class);
    }

    @Test
    void unknownEmailAndWrongPasswordGiveTheSameGenericError() {
        when(users.findWithDetailsByEmailIgnoreCase("ghost@example.com")).thenReturn(Optional.empty());
        ApiException unknown = catchApi(() -> service.login(new LoginRequest("ghost@example.com", PASSWORD), CLIENT));

        User real = userWithPassword(PASSWORD);
        when(users.findWithDetailsByEmailIgnoreCase("real@example.com")).thenReturn(Optional.of(real));
        ApiException wrong = catchApi(() -> service.login(new LoginRequest("real@example.com", "wrong-password-123"), CLIENT));

        assertThat(unknown.getCode()).isEqualTo("INVALID_CREDENTIALS").isEqualTo(wrong.getCode());
        assertThat(unknown.getMessage()).isEqualTo(wrong.getMessage());
        verify(loginAttempts).recordFailure(real.getId(), CLIENT);
    }

    @Test
    void lockedAccountIsRejectedEvenWithTheCorrectPassword() {
        User locked = userWithPassword(PASSWORD);
        locked.setLockedUntil(Instant.now().plusSeconds(600));
        when(users.findWithDetailsByEmailIgnoreCase("real@example.com")).thenReturn(Optional.of(locked));

        ApiException ex = catchApi(() -> service.login(new LoginRequest("real@example.com", PASSWORD), CLIENT));

        assertThat(ex.getCode()).isEqualTo("INVALID_CREDENTIALS");
        verifyNoInteractions(refreshTokens);
    }

    private User userWithPassword(String password) {
        User u = new User();
        u.setId(UUID.randomUUID());
        u.setEmail("real@example.com");
        u.setPasswordHash(encoder.encode(password));
        u.setCountryCode("NP");
        u.setCurrencyCode("NPR");
        u.setDisplayName("Real");
        return u;
    }

    private static ApiException catchApi(Runnable r) {
        try {
            r.run();
        } catch (ApiException e) {
            return e;
        }
        throw new AssertionError("expected ApiException");
    }
}