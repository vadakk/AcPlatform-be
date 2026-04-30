package com.acplatform.formative.dto;

import com.acplatform.common.enums.OverrideKind;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalTime;

public record SetOverrideRequest(

        @NotNull
        OverrideKind kind,

        /** Required when kind = RESCHEDULED. */
        LocalDate newDate,
        LocalTime newStartTime,
        LocalTime newEndTime,

        String note
) {}
