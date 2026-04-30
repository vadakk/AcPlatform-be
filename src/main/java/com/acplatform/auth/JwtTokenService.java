package com.acplatform.auth;

import com.acplatform.config.JwtProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import java.util.UUID;

/**
 * Encodes and decodes signed JWT access tokens (HS256).
 *
 * <p>Tokens carry only an opaque user identifier in `sub` plus the email
 * as a convenience claim. Roles are <strong>not</strong> embedded: they
 * are fetched from the DB on each authenticated request so role
 * grant/revoke takes effect immediately.</p>
 *
 * <p>Refresh tokens are <strong>not</strong> JWTs - they are random opaque
 * strings persisted as a SHA-256 hash; that flow lives in
 * {@link RefreshTokenService}.</p>
 */
@Service
public class JwtTokenService {

    private static final String CLAIM_EMAIL = "email";

    private final JwtProperties properties;
    private final SecretKey signingKey;
    private final Clock clock;

    @Autowired
    public JwtTokenService(JwtProperties properties) {
        this(properties, Clock.systemUTC());
    }

    /**
     * Test-friendly constructor accepting a fixed clock. Package-private
     * on purpose: not used by Spring's autowiring path.
     */
    JwtTokenService(JwtProperties properties, Clock clock) {
        this.properties = properties;
        this.clock = clock;
        this.signingKey = Keys.hmacShaKeyFor(
            properties.secret().getBytes(StandardCharsets.UTF_8)
        );
    }

    /**
     * Issues a signed access token for the given user.
     */
    public IssuedAccessToken issueAccessToken(UUID userId, String email) {
        Instant now = clock.instant();
        Instant expiresAt = now.plus(Duration.ofMinutes(properties.accessTokenTtlMinutes()));

        String token = Jwts.builder()
            .issuer(properties.issuer())
            .subject(userId.toString())
            .claim(CLAIM_EMAIL, email)
            .issuedAt(Date.from(now))
            .expiration(Date.from(expiresAt))
            .signWith(signingKey, Jwts.SIG.HS256)
            .compact();

        return new IssuedAccessToken(token, expiresAt);
    }

    /**
     * Parses and validates a token. Returns empty if the token is malformed,
     * expired, or signed with the wrong key.
     */
    public Optional<AuthenticatedUser> parse(String token) {
        try {
            Claims claims = Jwts.parser()
                .verifyWith(signingKey)
                .requireIssuer(properties.issuer())
                .clock(() -> Date.from(clock.instant()))
                .build()
                .parseSignedClaims(token)
                .getPayload();

            UUID userId = UUID.fromString(claims.getSubject());
            String email = claims.get(CLAIM_EMAIL, String.class);
            return Optional.of(new AuthenticatedUser(userId, email));
        } catch (JwtException | IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    public record IssuedAccessToken(String value, Instant expiresAt) {
    }

    public record AuthenticatedUser(UUID userId, String email) {
    }
}
