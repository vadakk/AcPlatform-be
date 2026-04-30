package com.acplatform.auth.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Returned by /register, /login and /refresh.
 *
 * <p>The refresh token is the plaintext value generated server-side - the
 * client must store it (typically in an httpOnly cookie or secure storage)
 * and present it to /refresh. The server only persists its SHA-256 hash.</p>
 */
public record AuthResponse(
    UUID userId,
    String email,
    String accessToken,
    Instant accessTokenExpiresAt,
    String refreshToken,
    Instant refreshTokenExpiresAt
) {
}
