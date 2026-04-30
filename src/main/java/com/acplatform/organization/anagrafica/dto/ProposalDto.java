package com.acplatform.organization.anagrafica.dto;

import com.acplatform.organization.anagrafica.ProposalEntityType;
import com.acplatform.organization.anagrafica.ProposalOperation;
import com.acplatform.organization.anagrafica.ProposalStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

public record ProposalDto(
        UUID id,
        UUID proposedById,
        String proposedByEmail,
        ProposalEntityType entityType,
        ProposalOperation operation,
        UUID targetId,
        String payload,
        ProposalStatus status,
        String reviewNote,
        UUID reviewedById,
        OffsetDateTime reviewedAt,
        OffsetDateTime createdAt
) {}
