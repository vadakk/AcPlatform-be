package com.acplatform.formative.dto;

import com.acplatform.common.enums.AccessRole;

import java.time.OffsetDateTime;
import java.util.UUID;

public record CollaboratorDto(
        UUID userId,
        String firstName,
        String lastName,
        String email,
        AccessRole accessRole,
        OffsetDateTime acceptedAt
) {}
