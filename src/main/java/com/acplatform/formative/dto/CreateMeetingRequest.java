package com.acplatform.formative.dto;

import com.acplatform.common.enums.Level;
import com.acplatform.common.enums.Recurrence;
import com.acplatform.common.enums.Visibility;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record CreateMeetingRequest(

        @NotBlank
        String title,

        String objective,
        String gospelPassage,
        String gospelText,
        String activityDescription,
        String description,

        @NotNull
        Visibility visibility,

        @NotNull
        Level level,

        /** Required when level = PARROCCHIALE. */
        UUID parishId,
        /** Required when level = DIOCESANO. */
        UUID dioceseId,
        /** Required when level = REGIONALE. */
        UUID regionId,

        /** Optional: ties this meeting to a formative module. */
        UUID moduleId,

        @NotNull
        OffsetDateTime scheduledAt,

        Integer durationMinutes,

        @NotNull
        Recurrence recurrence,

        /** Required when recurrence != UNA_TANTUM. */
        LocalDate recurrenceUntil,

        /** Which branches this meeting targets (at least one). */
        @NotEmpty
        List<UUID> branchIds
) {}
