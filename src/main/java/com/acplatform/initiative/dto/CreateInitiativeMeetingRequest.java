package com.acplatform.initiative.dto;

import com.acplatform.common.enums.Visibility;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Creates a structured meeting inside an initiative.
 * Level and entity are inherited from the parent initiative.
 * No module, no recurrence (always UNA_TANTUM).
 */
public record CreateInitiativeMeetingRequest(

        @NotBlank String title,

        String objective,
        String gospelPassage,
        String gospelText,
        String activityDescription,
        String description,

        @NotNull Visibility visibility,

        @NotNull OffsetDateTime scheduledAt,

        Integer durationMinutes,

        /** If null or empty, branches are inherited from the initiative. */
        List<UUID> branchIds
) {}
