package com.acplatform.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Self-registration payload. Roles are NOT chosen here: after registration
 * the user goes through an onboarding flow that creates {@code user_role}
 * rows linked to a level and entity.
 */
public record RegisterRequest(

    @NotBlank
    @Email
    @Size(max = 255)
    String email,

    @NotBlank
    @Size(min = 10, max = 128, message = "Password must be at least 10 characters")
    String password,

    @Size(max = 128)
    String firstName,

    @Size(max = 128)
    String lastName,

    @Size(max = 32)
    String phone
) {
}
