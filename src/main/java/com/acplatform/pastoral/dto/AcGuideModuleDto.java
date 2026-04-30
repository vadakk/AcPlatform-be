package com.acplatform.pastoral.dto;

import java.util.UUID;

public record AcGuideModuleDto(
        UUID id,
        String title,
        String description,
        String objective,
        String biblicalPassage,
        short orderIndex
) {}
