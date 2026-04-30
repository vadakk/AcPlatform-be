package com.acplatform.initiative.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalTime;

public record CreateSlotRequest(
        @NotBlank String title,
        @NotNull LocalDate dayDate,
        @NotNull LocalTime startTime,
        LocalTime endTime,
        Short orderIndex
) {}
