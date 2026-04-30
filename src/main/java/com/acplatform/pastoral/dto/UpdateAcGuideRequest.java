package com.acplatform.pastoral.dto;

import jakarta.validation.constraints.NotBlank;

public record UpdateAcGuideRequest(
        @NotBlank String title,
        String description,
        String objective,
        String gospelPassage
) {}
