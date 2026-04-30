package com.acplatform.pastoral.dto;

import java.util.List;
import java.util.UUID;

public record AcGuideDto(
        UUID id,
        UUID pastoralYearId,
        String pastoralYearLabel,
        UUID branchId,
        String branchLabel,
        String title,
        String description,
        String objective,
        String gospelPassage,
        List<AcGuideModuleDto> modules
) {}
