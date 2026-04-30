package com.acplatform.auth;

import com.acplatform.config.JwtProperties;
import com.acplatform.user.AppUser;
import com.acplatform.user.RefreshToken;
import com.acplatform.user.RefreshTokenRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.Optional;

/**
 * Issues, validates, rotates and revokes refresh tokens.
 *
 * <p>Refresh tokens are 32-byte random strings (256 bits of entropy). Only
 * their SHA-256 hash is persisted in {@code refresh_token.token_hash};
 * the plaintext value is returned to the client at issuance and never
 * stored.</p>
 *
 * <p>Reuse detection: when /refresh is called with a token whose hash is
 * present but already revoked, we revoke the entire family of live tokens
 * for that user. This is the standard mitigation against stolen refresh
 * tokens.</p>
 */
@Service
public class RefreshTokenService {

    private static final SecureRandom RNG = new SecureRandom();
    private static final int TOKEN_BYTES = 32;
    private static final Base64.Encoder URL_ENCODER = Base64.getUrlEncoder().withoutPadding();

    private final RefreshTokenRepository repository;
    private final JwtProperties properties;
    private final Clock clock;

    @Autowired
    public RefreshTokenService(RefreshTokenRepository repository, JwtProperties properties) {
        this(repository, properties, Clock.systemUTC());
    }

    /**
     * Test-friendly constructor with an injectable clock; package-private
     * so Spring does not pick it up as an autowire candidate.
     */
    RefreshTokenService(RefreshTokenRepository repository, JwtProperties properties, Clock clock) {
        this.repository = repository;
        this.properties = properties;
        this.clock = clock;
    }

    @Transactional
    public Issued issue(AppUser user, String userAgent, String ipAddress) {
        String plaintext = generatePlaintext();
        String hash = sha256(plaintext);

        Instant expiresAt = clock.instant().plus(Duration.ofDays(properties.refreshTokenTtlDays()));

        RefreshToken entity = RefreshToken.builder()
            .user(user)
            .tokenHash(hash)
            .expiresAt(expiresAt.atOffset(ZoneOffset.UTC))
            .userAgent(truncate(userAgent, 512))
            .ipAddress(ipAddress)
            .build();

        repository.save(entity);
        return new Issued(plaintext, expiresAt);
    }

    /**
     * Validates the presented plaintext refresh token. On success returns
     * the entity; on reuse of a revoked token returns empty AND revokes
     * all live tokens for the offending user.
     */
    @Transactional
    public Optional<RefreshToken> consumeForRotation(String plaintext) {
        String hash = sha256(plaintext);
        Optional<RefreshToken> found = repository.findByTokenHash(hash);
        if (found.isEmpty()) {
            return Optional.empty();
        }

        RefreshToken token = found.get();
        OffsetDateTime now = OffsetDateTime.now(clock);

        if (token.getRevokedAt() != null) {
            // Reuse of a revoked token: probable theft - kill the family.
            repository.revokeAllForUser(token.getUser().getId(), now);
            return Optional.empty();
        }

        if (token.getExpiresAt().isBefore(now)) {
            return Optional.empty();
        }

        // Rotate: revoke this one, caller will issue a fresh one.
        token.setRevokedAt(now);
        return Optional.of(token);
    }

    @Transactional
    public void revokeAllForUser(java.util.UUID userId) {
        repository.revokeAllForUser(userId, OffsetDateTime.now(clock));
    }

    @Transactional
    public boolean revokeIfPresent(String plaintext) {
        String hash = sha256(plaintext);
        return repository.findByTokenHash(hash).map(token -> {
            if (token.getRevokedAt() == null) {
                token.setRevokedAt(OffsetDateTime.now(clock));
            }
            return true;
        }).orElse(false);
    }

    private static String generatePlaintext() {
        byte[] bytes = new byte[TOKEN_BYTES];
        RNG.nextBytes(bytes);
        return URL_ENCODER.encodeToString(bytes);
    }

    private static String sha256(String input) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                .digest(input.getBytes(StandardCharsets.UTF_8));
            return hex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }

    private static String hex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    private static String truncate(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() > max ? value.substring(0, max) : value;
    }

    public record Issued(String plaintext, Instant expiresAt) {
    }
}
