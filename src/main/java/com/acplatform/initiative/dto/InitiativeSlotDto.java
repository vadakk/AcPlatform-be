package com.acplatform.initiative.dto;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.UUID;

public record InitiativeSlotDto(
        UUID id,
        UUID initiativeId,
        String title,
        LocalDate dayDate,
        LocalTime startTime,
        LocalTime endTime,
        short orderIndex,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {}
