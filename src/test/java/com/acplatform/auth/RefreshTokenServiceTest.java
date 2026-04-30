package com.acplatform.auth;

import com.acplatform.config.JwtProperties;
import com.acplatform.user.AppUser;
import com.acplatform.user.RefreshToken;
import com.acplatform.user.RefreshTokenRepository;
import com.acplatform.user.UserStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link RefreshTokenService} with a mocked repository.
 * The clock is fixed to make expiry checks deterministic.
 */
@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceTest {

    private static final Instant NOW = Instant.parse("2026-04-28T12:00:00Z");

    @Mock
    private RefreshTokenRepository repository;

    private JwtProperties properties;
    private Clock fixedClock;
    private RefreshTokenService service;
    private AppUser user;

    @BeforeEach
    void setUp() {
        properties = new JwtProperties("ac-platform-test",
            "test-secret-must-be-at-least-32-bytes-long-padding",
            15, 7);
        fixedClock = Clock.fixed(NOW, ZoneOffset.UTC);
        service = new RefreshTokenService(repository, properties, fixedClock);

        user = AppUser.builder()
            .email("test@ac.it")
            .passwordHash("irrelevant")
            .status(UserStatus.ACTIVE)
            .isSuperAdmin(false)
            .build();
        user.setId(UUID.randomUUID());
    }

    @Test
    void issue_persistsHashedToken_returnsPlaintext() {
        var issued = service.issue(user, "test-agent", "127.0.0.1");

        ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(repository).save(captor.capture());

        RefreshToken saved = captor.getValue();
        assertThat(saved.getUser()).isSameAs(user);
        assertThat(saved.getTokenHash())
            .as("hash must not equal plaintext")
            .isNotEqualTo(issued.plaintext())
            .hasSize(64);
        assertThat(saved.getRevokedAt()).isNull();
        assertThat(saved.getExpiresAt())
            .isEqualTo(NOW.plus(java.time.Duration.ofDays(7)).atOffset(ZoneOffset.UTC));
        assertThat(saved.getUserAgent()).isEqualTo("test-agent");
    }

    @Test
    void consumeForRotation_validToken_revokesAndReturnsIt() {
        // Issue a token first to know the plaintext.
        var issued = service.issue(user, "agent", "1.2.3.4");
        ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(repository).save(captor.capture());
        RefreshToken stored = captor.getValue();

        // Now stub the lookup for the rotation step.
        when(repository.findByTokenHash(stored.getTokenHash())).thenReturn(Optional.of(stored));

        Optional<RefreshToken> result = service.consumeForRotation(issued.plaintext());

        assertThat(result).isPresent();
        assertThat(result.get().getRevokedAt())
            .as("the consumed token must be marked revoked")
            .isEqualTo(OffsetDateTime.now(fixedClock));
    }

    @Test
    void consumeForRotation_unknownToken_returnsEmpty() {
        when(repository.findByTokenHash(any())).thenReturn(Optional.empty());

        Optional<RefreshToken> result = service.consumeForRotation("totally-bogus");

        assertThat(result).isEmpty();
        verify(repository, never()).revokeAllForUser(any(), any());
    }

    @Test
    void consumeForRotation_expiredToken_returnsEmpty() {
        RefreshToken expired = RefreshToken.builder()
            .user(user)
            .tokenHash("hash-irrelevant")
            .expiresAt(NOW.minusSeconds(1).atOffset(ZoneOffset.UTC))
            .build();
        when(repository.findByTokenHash(any())).thenReturn(Optional.of(expired));

        // We bypass the hash check by stubbing whatever hash gets computed.
        Optional<RefreshToken> result = service.consumeForRotation("any-plaintext");

        assertThat(result).isEmpty();
        verify(repository, never()).revokeAllForUser(any(), any());
    }

    @Test
    void consumeForRotation_alreadyRevokedToken_revokesEntireFamily() {
        // Reuse detection: presenting a revoked token implies it has been
        // captured by an attacker - revoke every live token for the user.
        RefreshToken revoked = RefreshToken.builder()
            .user(user)
            .tokenHash("hash-irrelevant")
            .expiresAt(NOW.plusSeconds(3600).atOffset(ZoneOffset.UTC))
            .revokedAt(NOW.minusSeconds(60).atOffset(ZoneOffset.UTC))
            .build();
        when(repository.findByTokenHash(any())).thenReturn(Optional.of(revoked));

        Optional<RefreshToken> result = service.consumeForRotation("any-plaintext");

        assertThat(result).isEmpty();
        verify(repository, times(1))
            .revokeAllForUser(eq(user.getId()), eq(OffsetDateTime.now(fixedClock)));
    }

    @Test
    void revokeIfPresent_unknownToken_returnsFalse() {
        when(repository.findByTokenHash(any())).thenReturn(Optional.empty());

        boolean revoked = service.revokeIfPresent("nope");

        assertThat(revoked).isFalse();
    }

    @Test
    void revokeIfPresent_knownToken_setsRevokedAtAndReturnsTrue() {
        RefreshToken active = RefreshToken.builder()
            .user(user)
            .tokenHash("hash")
            .expiresAt(NOW.plusSeconds(3600).atOffset(ZoneOffset.UTC))
            .build();
        when(repository.findByTokenHash(any())).thenReturn(Optional.of(active));

        boolean revoked = service.revokeIfPresent("plaintext");

        assertThat(revoked).isTrue();
        assertThat(active.getRevokedAt()).isEqualTo(OffsetDateTime.now(fixedClock));
    }
}
