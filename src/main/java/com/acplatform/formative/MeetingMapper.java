package com.acplatform.formative;

import com.acplatform.common.enums.OverrideKind;
import com.acplatform.formative.dto.CollaboratorDto;
import com.acplatform.formative.dto.MeetingDto;
import com.acplatform.formative.dto.OccurrenceDto;
import com.acplatform.user.AppUser;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

@Component
public class MeetingMapper {

    /**
     * Maps a Meeting to MeetingDto. Sensitive content fields (objective, gospel,
     * activityDescription) are included only when {@code showDetails} is true.
     */
    public MeetingDto toDto(Meeting meeting,
                            List<MeetingBranch> branches,
                            List<MeetingCollaborator> collaborators,
                            boolean showDetails) {
        List<CollaboratorDto> collabDtos = showDetails
                ? collaborators.stream().map(this::toCollaboratorDto).toList()
                : List.of();

        return new MeetingDto(
                meeting.getId(),
                meeting.getTitle(),
                meeting.getDescription(),
                showDetails ? meeting.getObjective() : null,
                showDetails ? meeting.getObjectiveStatus() : null,
                showDetails ? meeting.getGospelPassage() : null,
                showDetails ? meeting.getGospelText() : null,
                showDetails ? meeting.getActivityDescription() : null,
                showDetails ? meeting.getActivityStatus() : null,
                meeting.getVisibility(),
                meeting.getPublishedAt() != null,
                meeting.getPublishedAt(),
                meeting.getLevel(),
                meeting.getParish()  != null ? meeting.getParish().getId()  : null,
                meeting.getParish()  != null ? meeting.getParish().getName() : null,
                meeting.getDiocese() != null ? meeting.getDiocese().getId() : null,
                meeting.getDiocese() != null ? meeting.getDiocese().getName() : null,
                meeting.getRegion()  != null ? meeting.getRegion().getId()  : null,
                meeting.getRegion()  != null ? meeting.getRegion().getName() : null,
                meeting.getModule()  != null ? meeting.getModule().getId()  : null,
                meeting.getModule()  != null ? meeting.getModule().getTitle() : null,
                meeting.getScheduledAt(),
                meeting.getDurationMinutes(),
                meeting.getRecurrence(),
                meeting.getRecurrenceUntil(),
                branches.stream().map(b -> b.getBranch().getId()).toList(),
                meeting.getCreatedBy() != null ? meeting.getCreatedBy().getId() : null,
                meeting.getCreatedBy() != null ? meeting.getCreatedBy().getFirstName() : null,
                meeting.getCreatedBy() != null ? meeting.getCreatedBy().getLastName() : null,
                collabDtos,
                meeting.getCreatedAt(),
                meeting.getUpdatedAt()
        );
    }

    public OccurrenceDto toOccurrenceDto(Meeting meeting, LocalDate date,
                                          LocalTime startTime, LocalTime endTime,
                                          OverrideKind overrideKind) {
        return new OccurrenceDto(
                meeting.getId(),
                meeting.getTitle(),
                date,
                startTime,
                endTime,
                overrideKind
        );
    }

    private CollaboratorDto toCollaboratorDto(MeetingCollaborator mc) {
        AppUser u = mc.getUser();
        return new CollaboratorDto(
                u.getId(),
                u.getFirstName(),
                u.getLastName(),
                u.getEmail(),
                mc.getAccessRole(),
                mc.getAcceptedAt()
        );
    }

    /** Resolves the collaborator and editor UUID sets needed by PermissionService. */
    public static CollaboratorSets extractCollaboratorSets(List<MeetingCollaborator> collaborators) {
        var allIds = collaborators.stream().map(c -> c.getUser().getId()).collect(java.util.stream.Collectors.toSet());
        var editorIds = collaborators.stream()
                .filter(c -> c.getAccessRole() == com.acplatform.common.enums.AccessRole.EDITOR)
                .map(c -> c.getUser().getId())
                .collect(java.util.stream.Collectors.toSet());
        return new CollaboratorSets(allIds, editorIds);
    }

    public record CollaboratorSets(java.util.Set<UUID> collaboratorIds, java.util.Set<UUID> editorIds) {}
}
