package com.acplatform.initiative.dto;

import com.acplatform.common.enums.Level;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Compact view used by the general calendar (one block per initiative). */
public record InitiativeSummaryDto(
        UUID id,
        String title,
        String kindLabel,
        Level level,
        UUID parishId,
        UUID dioceseId,
        UUID regionId,
        LocalDate startDate,
        LocalDate endDate,
        String location,
        List<UUID> branchIds
) {}
