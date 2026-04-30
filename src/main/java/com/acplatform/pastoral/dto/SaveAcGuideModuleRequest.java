package com.acplatform.pastoral.dto;

import jakarta.validation.constraints.NotBlank;

public record SaveAcGuideModuleRequest(
        @NotBlank String title,
        String description,
        String objective,
        String biblicalPassage,
        short orderIndex
) {}
