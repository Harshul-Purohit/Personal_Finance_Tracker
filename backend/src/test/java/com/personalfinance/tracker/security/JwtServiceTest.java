package com.personalfinance.tracker.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.personalfinance.tracker.model.User;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final String TEST_SECRET = "unit-test-signing-key-with-at-least-32-bytes";

    private AuthenticatedUser samplePrincipal() {
        User user = new User("Test User", "test@example.com", "hashed", Instant.now(), Instant.now());
        user.setId("user-123");
        return new AuthenticatedUser(user);
    }

    @Test
    void generateAndValidateTokenSucceedsForMatchingUser() {
        JwtService jwtService = new JwtService(TEST_SECRET, 3600000L);
        AuthenticatedUser principal = samplePrincipal();

        String token = jwtService.generateToken(principal);

        assertThat(jwtService.extractEmail(token)).isEqualTo("test@example.com");
        assertThat(jwtService.isTokenValid(token, principal)).isTrue();
    }

    @Test
    void expiredTokenIsRejected() {
        JwtService expiredJwtService = new JwtService(TEST_SECRET, -1000L);
        JwtService validatorService = new JwtService(TEST_SECRET, 3600000L);
        AuthenticatedUser principal = samplePrincipal();

        String expiredToken = expiredJwtService.generateToken(principal);

        assertThatThrownBy(() -> validatorService.extractEmail(expiredToken))
                .isInstanceOf(ExpiredJwtException.class);
    }

    @Test
    void tokenSignedWithDifferentSecretIsRejected() {
        JwtService otherSigner = new JwtService("another-different-signing-key-32-bytes-long", 3600000L);
        JwtService validatorService = new JwtService(TEST_SECRET, 3600000L);
        String foreignToken = otherSigner.generateToken(samplePrincipal());

        assertThatThrownBy(() -> validatorService.extractEmail(foreignToken))
                .isInstanceOf(JwtException.class);
    }

    @Test
    void malformedTokenIsRejected() {
        JwtService validatorService = new JwtService(TEST_SECRET, 3600000L);

        assertThatThrownBy(() -> validatorService.extractEmail("not.a.valid.jwt"))
                .isInstanceOf(JwtException.class);
    }

    @Test
    void blankOrShortSecretThrowsAtStartup() {
        assertThatThrownBy(() -> new JwtService("", 3600000L))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> new JwtService("short-secret", 3600000L))
                .isInstanceOf(IllegalStateException.class);
    }
}
