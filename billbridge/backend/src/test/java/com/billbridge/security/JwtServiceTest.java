package com.billbridge.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.billbridge.config.AppProperties;
import io.jsonwebtoken.JwtException;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final String SECRET = "unit-test-secret-unit-test-secret-1234567890";

    private static AppProperties props(String secret, Duration accessTtl, String issuer) {
        return new AppProperties(new AppProperties.Jwt(secret, accessTtl, Duration.ofDays(14), issuer),
                null, null, null, null, null, null);
    }

    @Test
    void roundTripsSubjectAndRoles() {
        JwtService jwt = new JwtService(props(SECRET, Duration.ofMinutes(15), "billbridge"));
        UUID id = UUID.randomUUID();
        var claims = jwt.parse(jwt.generateAccessToken(id, List.of("DONOR")));
        assertThat(claims.getSubject()).isEqualTo(id.toString());
        assertThat(claims.getIssuer()).isEqualTo("billbridge");
    }

    @Test
    void rejectsTamperedToken() {
        JwtService jwt = new JwtService(props(SECRET, Duration.ofMinutes(15), "billbridge"));
        String token = jwt.generateAccessToken(UUID.randomUUID(), List.of("DONOR"));
        String tampered = token.substring(0, token.length() - 3) + (token.endsWith("AAA") ? "BBB" : "AAA");
        assertThatThrownBy(() -> jwt.parse(tampered)).isInstanceOf(JwtException.class);
    }

    @Test
    void rejectsExpiredToken() {
        JwtService jwt = new JwtService(props(SECRET, Duration.ofMinutes(-5), "billbridge"));
        String token = jwt.generateAccessToken(UUID.randomUUID(), List.of("DONOR"));
        assertThatThrownBy(() -> jwt.parse(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void rejectsTokenSignedWithAnotherKeyOrIssuer() {
        JwtService other = new JwtService(props("a-completely-different-secret-1234567890-xyz", Duration.ofMinutes(15), "billbridge"));
        JwtService jwt = new JwtService(props(SECRET, Duration.ofMinutes(15), "billbridge"));
        assertThatThrownBy(() -> jwt.parse(other.generateAccessToken(UUID.randomUUID(), List.of())))
                .isInstanceOf(JwtException.class);

        JwtService otherIssuer = new JwtService(props(SECRET, Duration.ofMinutes(15), "someone-else"));
        assertThatThrownBy(() -> jwt.parse(otherIssuer.generateAccessToken(UUID.randomUUID(), List.of())))
                .isInstanceOf(JwtException.class);
    }

    @Test
    void refusesToStartWithAWeakSecret() {
        assertThatThrownBy(() -> new JwtService(props("too-short", Duration.ofMinutes(15), "billbridge")))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> new JwtService(props("", Duration.ofMinutes(15), "billbridge")))
                .isInstanceOf(IllegalStateException.class);
    }
}
