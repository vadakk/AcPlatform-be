package com.acplatform.formative.dto;

import com.acplatform.common.enums.OverrideKind;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

/**
 * A single computed occurrence of a meeting.
 * For RESCHEDULED overrides, {@code date}, {@code startTime}, and
 * {@code endTime} already reflect the new schedule.
 */
public record OccurrenceDto(
        UUID meetingId,
        String meetingTitle,
        LocalDate date,
        LocalTime startTime,
        LocalTime endTime,
        /** Null for normal occurrences; RESCHEDULED or KEEP_DESPITE_HOLIDAY when an override applies. */
        OverrideKind overrideKind
) {}
