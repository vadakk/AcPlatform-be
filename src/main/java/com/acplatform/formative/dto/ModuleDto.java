package com.acplatform.formative.dto;

import com.acplatform.pastoral.dto.AcGuideModuleDto;

import java.time.LocalDate;
import java.util.UUID;

public record ModuleDto(
        UUID id,
        UUID pastoralYearId,
        String pastoralYearLabel,
        UUID acGroupId,
        String acGroupName,
        String title,
        String objective,
        String objectiveStatus,
        AcGuideModuleDto guideModule,
        LocalDate startDate,
        LocalDate endDate,
        int orderIndex
) {}
