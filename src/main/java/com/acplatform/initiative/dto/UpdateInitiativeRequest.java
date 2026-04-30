package com.acplatform.initiative.dto;

import com.acplatform.common.enums.Visibility;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record UpdateInitiativeRequest(
        String kindLabel,
        String title,
        String description,
        String objective,
        Visibility visibility,
        LocalDate startDate,
        LocalDate endDate,
        String location,
        List<UUID> branchIds
) {}
