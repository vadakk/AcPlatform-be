package com.acplatform.auth;

import com.acplatform.config.JwtProperties;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Pure unit tests for {@link JwtTokenService}. No Spring context, no DB.
 * The clock is fixed so we can drive expiry deterministically.
 */
class JwtTokenServiceTest {

    private static final String SECRET = "test-secret-must-be-at-least-32-bytes-long-padding";
    private static final String ISSUER = "ac-platform-test";

    private final JwtProperties properties = new JwtProperties(ISSUER, SECRET, 15, 7);

    @Test
    void issueAndParse_roundtripsClaims() {
        JwtTokenService service = new JwtTokenService(properties);
        UUID userId = UUID.randomUUID();

        var token = service.issueAccessToken(userId, "user@ac.it");
        var parsed = service.parse(token.value());

        assertThat(parsed).isPresent();
        assertThat(parsed.get().userId()).isEqualTo(userId);
        assertThat(parsed.get().email()).isEqualTo("user@ac.it");
        assertThat(token.expiresAt()).isAfter(Instant.now());
    }

    @Test
    void parse_expiredToken_returnsEmpty() {
        Instant inThePast = Instant.parse("2020-01-01T00:00:00Z");
        Clock pastClock = Clock.fixed(inThePast, ZoneOffset.UTC);
        JwtTokenService issuer = new JwtTokenService(properties, pastClock);
        var token = issuer.issueAccessToken(UUID.randomUUID(), "x@y.it");

        // Verifier with current clock - the token from 2020 is long expired.
        JwtTokenService verifier = new JwtTokenService(properties);
        assertThat(verifier.parse(token.value())).isEmpty();
    }

    @Test
    void parse_wrongIssuer_returnsEmpty() {
        JwtProperties otherIssuer = new JwtProperties("malicious-issuer", SECRET, 15, 7);
        JwtTokenService issuer = new JwtTokenService(otherIssuer);
        var token = issuer.issueAccessToken(UUID.randomUUID(), "x@y.it");

        JwtTokenService verifier = new JwtTokenService(properties);
        assertThat(verifier.parse(token.value())).isEmpty();
    }

    @Test
    void parse_wrongSecret_returnsEmpty() {
        String otherSecret = "different-secret-also-32-bytes-long-yes-it-is";
        JwtProperties otherProperties = new JwtProperties(ISSUER, otherSecret, 15, 7);
        JwtTokenService issuer = new JwtTokenService(otherProperties);
        var token = issuer.issueAccessToken(UUID.randomUUID(), "x@y.it");

        JwtTokenService verifier = new JwtTokenService(properties);
        assertThat(verifier.parse(token.value())).isEmpty();
    }

    @Test
    void parse_malformedInput_returnsEmptyWithoutThrowing() {
        JwtTokenService service = new JwtTokenService(properties);
        assertThat(service.parse("")).isEmpty();
        assertThat(service.parse("not.a.jwt")).isEmpty();
        assertThat(service.parse("garbage")).isEmpty();
    }

    @Test
    void issuedTokenExpiry_matchesConfiguredTtl() {
        Instant fixedNow = Instant.parse("2026-04-28T12:00:00Z");
        Clock clock = Clock.fixed(fixedNow, ZoneOffset.UTC);
        JwtTokenService service = new JwtTokenService(properties, clock);

        var token = service.issueAccessToken(UUID.randomUUID(), "x@y.it");

        assertThat(token.expiresAt()).isEqualTo(fixedNow.plus(Duration.ofMinutes(15)));
    }
}
