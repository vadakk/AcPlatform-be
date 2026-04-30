package com.acplatform.formative.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.UUID;

public record CreateModuleRequest(
        @NotNull UUID pastoralYearId,
        @NotNull UUID acGroupId,
        @NotBlank String title,
        String objective,
        UUID guideModuleId,
        LocalDate startDate,
        LocalDate endDate,
        int orderIndex
) {}
