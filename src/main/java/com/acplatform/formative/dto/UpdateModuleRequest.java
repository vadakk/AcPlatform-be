package com.acplatform.formative.dto;

import jakarta.validation.constraints.NotBlank;

import java.time.LocalDate;
import java.util.UUID;

public record UpdateModuleRequest(
        @NotBlank String title,
        String objective,
        UUID guideModuleId,
        LocalDate startDate,
        LocalDate endDate,
        int orderIndex
) {}
