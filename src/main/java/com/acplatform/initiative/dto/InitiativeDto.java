package com.acplatform.initiative.dto;

import com.acplatform.common.enums.Level;
import com.acplatform.common.enums.TextStatus;
import com.acplatform.common.enums.Visibility;
import com.acplatform.formative.dto.CollaboratorDto;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record InitiativeDto(
        UUID id,
        UUID pastoralYearId,
        Level level,
        UUID parishId,   String parishName,
        UUID dioceseId,  String dioceseName,
        UUID regionId,   String regionName,
        String kindLabel,
        String title,
        String description,
        /** Null when caller cannot see details (RISERVATO + not collaborator). */
        String objective,
        TextStatus objectiveStatus,
        LocalDate startDate,
        LocalDate endDate,
        String location,
        Visibility visibility,
        boolean published,
        OffsetDateTime publishedAt,
        List<UUID> branchIds,
        UUID createdById,
        String createdByFirstName,
        String createdByLastName,
        /** Empty when caller cannot see details. */
        List<CollaboratorDto> collaborators,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {}
