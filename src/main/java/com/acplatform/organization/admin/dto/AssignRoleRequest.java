package com.acplatform.organization.admin.dto;

import com.acplatform.common.enums.Level;
import com.acplatform.user.Role;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record AssignRoleRequest(
        @NotNull UUID userId,
        @NotNull Role role,
        @NotNull Level level,
        /** Null for NAZIONALE. */
        UUID entityId,
        /** Optional: scopes the role to a specific branch. */
        UUID branchId
) {}
