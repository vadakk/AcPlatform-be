package com.acplatform.organization.admin.dto;

import com.acplatform.common.enums.Level;
import com.acplatform.user.Role;

import java.time.OffsetDateTime;
import java.util.UUID;

public record UserRoleDto(
        UUID id,
        UUID userId,
        String userEmail,
        String userFirstName,
        String userLastName,
        Role role,
        Level level,
        UUID parishId,
        UUID dioceseId,
        UUID regionId,
        UUID branchId,
        OffsetDateTime grantedAt
) {}
