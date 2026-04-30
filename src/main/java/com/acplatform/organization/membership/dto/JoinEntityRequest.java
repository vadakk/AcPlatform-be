package com.acplatform.organization.membership.dto;

import com.acplatform.common.enums.Level;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record JoinEntityRequest(
        @NotNull Level level,
        /** UUID of the parish/diocese/region. Null only for NAZIONALE. */
        UUID entityId
) {}
