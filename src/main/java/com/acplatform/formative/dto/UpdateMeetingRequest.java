package com.acplatform.formative.dto;

import com.acplatform.common.enums.Recurrence;
import com.acplatform.common.enums.Visibility;
import jakarta.validation.constraints.NotBlank;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**
 * All fields are optional — only non-null values are applied.
 * level / parishId / dioceseId / regionId cannot be changed after creation.
 */
public record UpdateMeetingRequest(

        @NotBlank
        String title,

        String objective,
        String gospelPassage,
        String gospelText,
        String activityDescription,
        String description,

        Visibility visibility,

        UUID moduleId,

        OffsetDateTime scheduledAt,
        Integer durationMinutes,
        Recurrence recurrence,
        LocalDate recurrenceUntil,

        /** When non-null, replaces the full branch list for this meeting. */
        List<UUID> branchIds
) {}
