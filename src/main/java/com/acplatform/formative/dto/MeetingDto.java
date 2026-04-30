package com.acplatform.formative.dto;

import com.acplatform.common.enums.Level;
import com.acplatform.common.enums.Recurrence;
import com.acplatform.common.enums.TextStatus;
import com.acplatform.common.enums.Visibility;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Full meeting representation. Sensitive content fields (objective, gospel,
 * activityDescription) are null when the meeting is RISERVATO and the caller
 * is not the creator or a collaborator.
 */
public record MeetingDto(
        UUID id,

        String title,
        String description,

        /** Null when caller cannot see details (RISERVATO + not inner circle). */
        String objective,
        TextStatus objectiveStatus,
        String gospelPassage,
        String gospelText,
        String activityDescription,
        TextStatus activityStatus,

        Visibility visibility,
        boolean published,
        OffsetDateTime publishedAt,

        Level level,
        UUID parishId,
        String parishName,
        UUID dioceseId,
        String dioceseName,
        UUID regionId,
        String regionName,

        UUID moduleId,
        String moduleTitle,

        OffsetDateTime scheduledAt,
        Integer durationMinutes,
        Recurrence recurrence,
        LocalDate recurrenceUntil,

        List<UUID> branchIds,

        UUID creatorId,
        String creatorFirstName,
        String creatorLastName,

        /** Only populated when caller can see details. */
        List<CollaboratorDto> collaborators,

        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {}
