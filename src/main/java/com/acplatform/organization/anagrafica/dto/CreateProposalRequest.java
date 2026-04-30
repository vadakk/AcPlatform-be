package com.acplatform.organization.anagrafica.dto;

import com.acplatform.organization.anagrafica.ProposalEntityType;
import com.acplatform.organization.anagrafica.ProposalOperation;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record CreateProposalRequest(
        @NotNull ProposalEntityType entityType,
        @NotNull ProposalOperation operation,
        /** Null for CREATE; required for UPDATE/DELETE. */
        UUID targetId,
        /** JSON string with proposed fields. */
        @NotBlank String payload
) {}
