package com.acplatform.pastoral.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record CreateAcGuideRequest(
        @NotNull UUID pastoralYearId,
        UUID branchId,
        @NotBlank String title,
        String description,
        String objective,
        String gospelPassage
) {}
