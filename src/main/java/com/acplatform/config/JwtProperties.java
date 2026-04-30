package com.acplatform.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Strongly-typed JWT configuration bound from `ac.jwt.*` properties.
 * The secret is required to be at least 32 bytes so HS256 keys cannot be
 * weak by accident; the encoder will refuse shorter keys at runtime
 * regardless, this is just an early fail-fast.
 */
@Validated
@ConfigurationProperties(prefix = "ac.jwt")
public record JwtProperties(

    @NotBlank
    String issuer,

    @NotBlank
    @Size(min = 32, message = "JWT secret must be at least 32 bytes for HS256")
    String secret,

    @Min(1)
    int accessTokenTtlMinutes,

    @Min(1)
    int refreshTokenTtlDays
) {
}
