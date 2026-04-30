package com.acplatform.initiative.dto;

import com.acplatform.common.enums.Level;
import com.acplatform.common.enums.Visibility;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record CreateInitiativeRequest(

        @NotNull UUID pastoralYearId,

        @NotBlank String kindLabel,
        @NotBlank String title,

        String description,
        String objective,

        @NotNull Visibility visibility,
        @NotNull Level level,

        UUID parishId,
        UUID dioceseId,
        UUID regionId,

        @NotNull LocalDate startDate,
        @NotNull LocalDate endDate,

        String location,

        @NotEmpty List<UUID> branchIds
) {}
