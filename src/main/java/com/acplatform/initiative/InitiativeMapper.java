package com.acplatform.initiative;

import com.acplatform.formative.dto.CollaboratorDto;
import com.acplatform.initiative.dto.InitiativeDto;
import com.acplatform.initiative.dto.InitiativeSlotDto;
import com.acplatform.initiative.dto.InitiativeSummaryDto;
import com.acplatform.user.AppUser;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
public class InitiativeMapper {

    public InitiativeDto toDto(Initiative i,
                               List<InitiativeParticipatingBranch> branches,
                               List<InitiativeCollaborator> collaborators,
                               boolean showDetails) {
        List<CollaboratorDto> collabDtos = showDetails
                ? collaborators.stream().map(this::toCollaboratorDto).toList()
                : List.of();

        return new InitiativeDto(
                i.getId(),
                i.getPastoralYear().getId(),
                i.getLevel(),
                i.getParish()  != null ? i.getParish().getId()   : null,
                i.getParish()  != null ? i.getParish().getName() : null,
                i.getDiocese() != null ? i.getDiocese().getId()  : null,
                i.getDiocese() != null ? i.getDiocese().getName(): null,
                i.getRegion()  != null ? i.getRegion().getId()   : null,
                i.getRegion()  != null ? i.getRegion().getName() : null,
                i.getKindLabel(),
                i.getTitle(),
                i.getDescription(),
                showDetails ? i.getObjective()       : null,
                showDetails ? i.getObjectiveStatus() : null,
                i.getStartDate(),
                i.getEndDate(),
                i.getLocation(),
                i.getVisibility(),
                i.getPublishedAt() != null,
                i.getPublishedAt(),
                branches.stream().map(b -> b.getBranch().getId()).toList(),
                i.getCreatedBy() != null ? i.getCreatedBy().getId()        : null,
                i.getCreatedBy() != null ? i.getCreatedBy().getFirstName() : null,
                i.getCreatedBy() != null ? i.getCreatedBy().getLastName()  : null,
                collabDtos,
                i.getCreatedAt(),
                i.getUpdatedAt()
        );
    }

    public InitiativeSummaryDto toSummaryDto(Initiative i,
                                              List<InitiativeParticipatingBranch> branches) {
        return new InitiativeSummaryDto(
                i.getId(),
                i.getTitle(),
                i.getKindLabel(),
                i.getLevel(),
                i.getParish()  != null ? i.getParish().getId()  : null,
                i.getDiocese() != null ? i.getDiocese().getId() : null,
                i.getRegion()  != null ? i.getRegion().getId()  : null,
                i.getStartDate(),
                i.getEndDate(),
                i.getLocation(),
                branches.stream().map(b -> b.getBranch().getId()).toList()
        );
    }

    public InitiativeSlotDto toSlotDto(InitiativeSlot s) {
        return new InitiativeSlotDto(
                s.getId(),
                s.getInitiative().getId(),
                s.getTitle(),
                s.getDayDate(),
                s.getStartTime(),
                s.getEndTime(),
                s.getOrderIndex() != null ? s.getOrderIndex() : 0,
                s.getCreatedAt(),
                s.getUpdatedAt()
        );
    }

    private CollaboratorDto toCollaboratorDto(InitiativeCollaborator ic) {
        AppUser u = ic.getUser();
        return new CollaboratorDto(
                u.getId(),
                u.getFirstName(),
                u.getLastName(),
                u.getEmail(),
                ic.getAccessRole(),
                ic.getAcceptedAt()
        );
    }

    public static CollaboratorSets extractCollaboratorSets(List<InitiativeCollaborator> collaborators) {
        Set<UUID> allIds = collaborators.stream()
                .map(c -> c.getUser().getId()).collect(Collectors.toSet());
        Set<UUID> editorIds = collaborators.stream()
                .filter(c -> c.getAccessRole() == com.acplatform.common.enums.AccessRole.EDITOR)
                .map(c -> c.getUser().getId()).collect(Collectors.toSet());
        return new CollaboratorSets(allIds, editorIds);
    }

    public record CollaboratorSets(Set<UUID> collaboratorIds, Set<UUID> editorIds) {}
}
