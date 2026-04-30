package com.acplatform.initiative.dto;

import java.time.LocalDate;
import java.time.LocalTime;

public record UpdateSlotRequest(
        String title,
        LocalDate dayDate,
        LocalTime startTime,
        LocalTime endTime,
        Short orderIndex
) {}
