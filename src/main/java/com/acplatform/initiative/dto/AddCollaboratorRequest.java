package com.acplatform.initiative.dto;

import com.acplatform.common.enums.AccessRole;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record AddCollaboratorRequest(
        @NotNull UUID userId,
        @NotNull AccessRole accessRole
) {}
