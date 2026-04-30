package com.acplatform.initiative;

import com.acplatform.common.ContentRef;
import com.acplatform.common.enums.Recurrence;
import com.acplatform.common.enums.TextStatus;
import com.acplatform.common.enums.Visibility;
import com.acplatform.formative.Meeting;
import com.acplatform.formative.MeetingBranch;
import com.acplatform.formative.MeetingBranchRepository;
import com.acplatform.formative.MeetingCollaboratorRepository;
import com.acplatform.formative.MeetingMapper;
import com.acplatform.formative.MeetingRepository;
import com.acplatform.initiative.InitiativeMapper.CollaboratorSets;
import com.acplatform.initiative.dto.AddCollaboratorRequest;
import com.acplatform.initiative.dto.CreateInitiativeMeetingRequest;
import com.acplatform.initiative.dto.CreateInitiativeRequest;
import com.acplatform.initiative.dto.CreateSlotRequest;
import com.acplatform.initiative.dto.InitiativeDto;
import com.acplatform.initiative.dto.InitiativeScheduleDto;
import com.acplatform.initiative.dto.InitiativeSlotDto;
import com.acplatform.initiative.dto.InitiativeSummaryDto;
import com.acplatform.initiative.dto.UpdateInitiativeRequest;
import com.acplatform.initiative.dto.UpdateSlotRequest;
import com.acplatform.formative.dto.CollaboratorDto;
import com.acplatform.formative.dto.MeetingDto;
import com.acplatform.organization.Branch;
import com.acplatform.organization.BranchRepository;
import com.acplatform.organization.DioceseRepository;
import com.acplatform.organization.ParishRepository;
import com.acplatform.organization.RegionRepository;
import com.acplatform.pastoral.PastoralYearRepository;
import com.acplatform.user.AppUser;
import com.acplatform.user.AppUserRepository;
import com.acplatform.user.PermissionService;
import com.acplatform.user.UserReachService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class InitiativeService {

    private final InitiativeRepository              initiativeRepo;
    private final InitiativeParticipatingBranchRepository participatingBranchRepo;
    private final InitiativeCollaboratorRepository  collaboratorRepo;
    private final InitiativeSlotRepository          slotRepo;
    private final MeetingRepository                 meetingRepo;
    private final MeetingBranchRepository           meetingBranchRepo;
    private final PastoralYearRepository            pastoralYearRepo;
    private final ParishRepository                  parishRepo;
    private final DioceseRepository                 dioceseRepo;
    private final RegionRepository                  regionRepo;
    private final BranchRepository                  branchRepo;
    private final AppUserRepository                 userRepo;
    private final PermissionService                 permissionService;
    private final UserReachService                  reachService;
    private final InitiativeMapper                  mapper;
    private final MeetingMapper                     meetingMapper;

    public InitiativeService(InitiativeRepository initiativeRepo,
                              InitiativeParticipatingBranchRepository participatingBranchRepo,
                              InitiativeCollaboratorRepository collaboratorRepo,
                              InitiativeSlotRepository slotRepo,
                              MeetingRepository meetingRepo,
                              MeetingBranchRepository meetingBranchRepo,
                              PastoralYearRepository pastoralYearRepo,
                              ParishRepository parishRepo,
                              DioceseRepository dioceseRepo,
                              RegionRepository regionRepo,
                              BranchRepository branchRepo,
                              AppUserRepository userRepo,
                              PermissionService permissionService,
                              UserReachService reachService,
                              InitiativeMapper mapper,
                              MeetingMapper meetingMapper) {
        this.initiativeRepo          = initiativeRepo;
        this.participatingBranchRepo = participatingBranchRepo;
        this.collaboratorRepo        = collaboratorRepo;
        this.slotRepo                = slotRepo;
        this.meetingRepo             = meetingRepo;
        this.meetingBranchRepo       = meetingBranchRepo;
        this.pastoralYearRepo        = pastoralYearRepo;
        this.parishRepo              = parishRepo;
        this.dioceseRepo             = dioceseRepo;
        this.regionRepo              = regionRepo;
        this.branchRepo              = branchRepo;
        this.userRepo                = userRepo;
        this.permissionService       = permissionService;
        this.reachService            = reachService;
        this.mapper                  = mapper;
        this.meetingMapper           = meetingMapper;
    }

    // -------------------------------------------------------------------------
    // CRUD
    // -------------------------------------------------------------------------

    public InitiativeDto create(CreateInitiativeRequest req, UUID callerId) {
        if (!permissionService.canCreate(callerId, req.level(),
                req.parishId(), req.dioceseId(), req.regionId(), req.branchIds())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "No authoring role at the requested level and entity");
        }
        if (req.startDate().isAfter(req.endDate())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "startDate must not be after endDate");
        }

        AppUser creator = loadUser(callerId);

        Initiative initiative = Initiative.builder()
                .pastoralYear(pastoralYearRepo.getReferenceById(req.pastoralYearId()))
                .level(req.level())
                .parish(req.parishId()  != null ? parishRepo.getReferenceById(req.parishId())    : null)
                .diocese(req.dioceseId() != null ? dioceseRepo.getReferenceById(req.dioceseId()) : null)
                .region(req.regionId()  != null ? regionRepo.getReferenceById(req.regionId())    : null)
                .kindLabel(req.kindLabel())
                .title(req.title())
                .description(req.description())
                .objective(req.objective())
                .objectiveStatus(TextStatus.DRAFT)
                .startDate(req.startDate())
                .endDate(req.endDate())
                .location(req.location())
                .visibility(req.visibility() != null ? req.visibility() : Visibility.PUBBLICO)
                .createdBy(creator)
                .build();

        initiative = initiativeRepo.save(initiative);
        saveBranches(initiative, req.branchIds());

        List<InitiativeParticipatingBranch> branches = participatingBranchRepo.findByInitiativeId(initiative.getId());
        return mapper.toDto(initiative, branches, List.of(), true);
    }

    @Transactional(readOnly = true)
    public InitiativeDto getById(UUID initiativeId, UUID callerId) {
        Initiative initiative = requireInitiative(initiativeId);
        List<InitiativeCollaborator> collabs = collaboratorRepo.findByInitiativeId(initiativeId);
        CollaboratorSets sets = InitiativeMapper.extractCollaboratorSets(collabs);

        ContentRef ref = toContentRef(initiative, sets);
        var reach = reachService.computeReach(callerId);
        if (!permissionService.canRead(reach, callerId, ref)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        boolean showDetails = permissionService.canSeeDetails(reach, callerId, ref);
        List<InitiativeParticipatingBranch> branches = participatingBranchRepo.findByInitiativeId(initiativeId);
        return mapper.toDto(initiative, branches, collabs, showDetails);
    }

    public InitiativeDto update(UUID initiativeId, UpdateInitiativeRequest req, UUID callerId) {
        Initiative initiative = requireInitiative(initiativeId);
        List<InitiativeCollaborator> collabs = collaboratorRepo.findByInitiativeId(initiativeId);
        CollaboratorSets sets = InitiativeMapper.extractCollaboratorSets(collabs);

        if (!permissionService.canEdit(callerId, initiative.getCreatedBy().getId(), sets.editorIds())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        if (req.kindLabel()   != null) initiative.setKindLabel(req.kindLabel());
        if (req.title()       != null) initiative.setTitle(req.title());
        if (req.description() != null) initiative.setDescription(req.description());
        if (req.objective()   != null) initiative.setObjective(req.objective());
        if (req.visibility()  != null) initiative.setVisibility(req.visibility());
        if (req.location()    != null) initiative.setLocation(req.location());

        if (req.startDate() != null || req.endDate() != null) {
            var newStart = req.startDate() != null ? req.startDate() : initiative.getStartDate();
            var newEnd   = req.endDate()   != null ? req.endDate()   : initiative.getEndDate();
            if (newStart.isAfter(newEnd)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "startDate must not be after endDate");
            }
            initiative.setStartDate(newStart);
            initiative.setEndDate(newEnd);
        }

        if (req.branchIds() != null && !req.branchIds().isEmpty()) {
            participatingBranchRepo.deleteAll(participatingBranchRepo.findByInitiativeId(initiativeId));
            saveBranches(initiative, req.branchIds());
        }

        initiative = initiativeRepo.save(initiative);
        List<InitiativeParticipatingBranch> branches = participatingBranchRepo.findByInitiativeId(initiativeId);
        return mapper.toDto(initiative, branches, collabs, true);
    }

    public void delete(UUID initiativeId, UUID callerId) {
        Initiative initiative = requireInitiative(initiativeId);
        requireEditor(initiative, callerId);
        initiative.setDeletedAt(OffsetDateTime.now());
        initiativeRepo.save(initiative);
    }

    // -------------------------------------------------------------------------
    // Publish / unpublish
    // -------------------------------------------------------------------------

    public void publish(UUID initiativeId, UUID callerId) {
        Initiative initiative = requireInitiative(initiativeId);
        requireEditor(initiative, callerId);
        if (initiative.getPublishedAt() == null) {
            initiative.setPublishedAt(OffsetDateTime.now());
            initiativeRepo.save(initiative);
        }
    }

    public void unpublish(UUID initiativeId, UUID callerId) {
        Initiative initiative = requireInitiative(initiativeId);
        requireEditor(initiative, callerId);
        if (initiative.getPublishedAt() != null) {
            initiative.setPublishedAt(null);
            initiativeRepo.save(initiative);
        }
    }

    // -------------------------------------------------------------------------
    // Meetings inside the initiative
    // -------------------------------------------------------------------------

    public MeetingDto addMeeting(UUID initiativeId, CreateInitiativeMeetingRequest req, UUID callerId) {
        Initiative initiative = requireInitiative(initiativeId);
        requireEditor(initiative, callerId);

        List<UUID> branchIds = resolveBranchIds(initiative, req.branchIds());

        Meeting meeting = Meeting.builder()
                .initiative(initiative)
                .level(initiative.getLevel())
                .parish(initiative.getParish())
                .diocese(initiative.getDiocese())
                .region(initiative.getRegion())
                .title(req.title())
                .objective(req.objective())
                .objectiveStatus(TextStatus.DRAFT)
                .gospelPassage(req.gospelPassage())
                .gospelText(req.gospelText())
                .activityDescription(req.activityDescription())
                .activityStatus(TextStatus.DRAFT)
                .description(req.description())
                .visibility(req.visibility())
                .scheduledAt(req.scheduledAt())
                .durationMinutes(req.durationMinutes())
                .recurrence(Recurrence.UNA_TANTUM)
                .createdBy(loadUser(callerId))
                .build();

        meeting = meetingRepo.save(meeting);
        for (UUID branchId : branchIds) {
            Branch b = branchRepo.findById(branchId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "Branch not found: " + branchId));
            meetingBranchRepo.save(MeetingBranch.builder().meeting(meeting).branch(b).build());
        }

        List<MeetingBranch> savedBranches = meetingBranchRepo.findByMeetingId(meeting.getId());
        return meetingMapper.toDto(meeting, savedBranches, List.of(), true);
    }

    public void removeMeeting(UUID initiativeId, UUID meetingId, UUID callerId) {
        Initiative initiative = requireInitiative(initiativeId);
        requireEditor(initiative, callerId);

        Meeting meeting = meetingRepo.findById(meetingId)
                .filter(m -> m.getDeletedAt() == null
                          && m.getInitiative() != null
                          && m.getInitiative().getId().equals(initiativeId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Meeting not found in this initiative"));

        meeting.setDeletedAt(OffsetDateTime.now());
        meetingRepo.save(meeting);
    }

    // -------------------------------------------------------------------------
    // Slots inside the initiative
    // -------------------------------------------------------------------------

    public InitiativeSlotDto addSlot(UUID initiativeId, CreateSlotRequest req, UUID callerId) {
        Initiative initiative = requireInitiative(initiativeId);
        requireEditor(initiative, callerId);

        InitiativeSlot slot = InitiativeSlot.builder()
                .initiative(initiative)
                .title(req.title())
                .dayDate(req.dayDate())
                .startTime(req.startTime())
                .endTime(req.endTime())
                .orderIndex(req.orderIndex() != null ? req.orderIndex() : 0)
                .build();

        return mapper.toSlotDto(slotRepo.save(slot));
    }

    public InitiativeSlotDto updateSlot(UUID initiativeId, UUID slotId,
                                         UpdateSlotRequest req, UUID callerId) {
        Initiative initiative = requireInitiative(initiativeId);
        requireEditor(initiative, callerId);

        InitiativeSlot slot = slotRepo.findById(slotId)
                .filter(s -> s.getInitiative().getId().equals(initiativeId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Slot not found in this initiative"));

        if (req.title()      != null) slot.setTitle(req.title());
        if (req.dayDate()    != null) slot.setDayDate(req.dayDate());
        if (req.startTime()  != null) slot.setStartTime(req.startTime());
        if (req.endTime()    != null) slot.setEndTime(req.endTime());
        if (req.orderIndex() != null) slot.setOrderIndex(req.orderIndex());

        return mapper.toSlotDto(slotRepo.save(slot));
    }

    public void removeSlot(UUID initiativeId, UUID slotId, UUID callerId) {
        Initiative initiative = requireInitiative(initiativeId);
        requireEditor(initiative, callerId);

        InitiativeSlot slot = slotRepo.findById(slotId)
                .filter(s -> s.getInitiative().getId().equals(initiativeId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Slot not found in this initiative"));

        slotRepo.delete(slot);
    }

    // -------------------------------------------------------------------------
    // Full schedule view
    // -------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public InitiativeScheduleDto getSchedule(UUID initiativeId, UUID callerId) {
        Initiative initiative = requireInitiative(initiativeId);
        List<InitiativeCollaborator> collabs = collaboratorRepo.findByInitiativeId(initiativeId);
        CollaboratorSets sets = InitiativeMapper.extractCollaboratorSets(collabs);

        ContentRef ref = toContentRef(initiative, sets);
        var reach = reachService.computeReach(callerId);
        if (!permissionService.canRead(reach, callerId, ref)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        boolean showDetails = permissionService.canSeeDetails(reach, callerId, ref);

        List<InitiativeParticipatingBranch> branches = participatingBranchRepo.findByInitiativeId(initiativeId);
        InitiativeDto initiativeDto = mapper.toDto(initiative, branches, collabs, showDetails);

        List<MeetingDto> meetings = meetingRepo
                .findByInitiativeIdAndDeletedAtIsNullOrderByScheduledAt(initiativeId)
                .stream()
                .map(m -> {
                    List<MeetingBranch> mb = meetingBranchRepo.findByMeetingId(m.getId());
                    return meetingMapper.toDto(m, mb, List.of(), showDetails);
                })
                .toList();

        List<InitiativeSlotDto> slots = slotRepo.findByInitiativeIdOrdered(initiativeId)
                .stream().map(mapper::toSlotDto).toList();

        return new InitiativeScheduleDto(initiativeDto, meetings, slots);
    }

    // -------------------------------------------------------------------------
    // Calendar view
    // -------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<InitiativeSummaryDto> getCalendar(java.time.LocalDate from,
                                                    java.time.LocalDate to,
                                                    UUID callerId) {
        var reach = reachService.computeReach(callerId);

        return initiativeRepo.findPublishedOverlapping(from, to)
                .stream()
                .filter(i -> {
                    List<InitiativeCollaborator> collabs = collaboratorRepo.findByInitiativeId(i.getId());
                    CollaboratorSets sets = InitiativeMapper.extractCollaboratorSets(collabs);
                    return permissionService.canRead(reach, callerId, toContentRef(i, sets));
                })
                .map(i -> {
                    List<InitiativeParticipatingBranch> br = participatingBranchRepo.findByInitiativeId(i.getId());
                    return mapper.toSummaryDto(i, br);
                })
                .toList();
    }

    // -------------------------------------------------------------------------
    // Collaborators
    // -------------------------------------------------------------------------

    public CollaboratorDto addCollaborator(UUID initiativeId, AddCollaboratorRequest req, UUID callerId) {
        Initiative initiative = requireInitiative(initiativeId);
        requireEditor(initiative, callerId);

        AppUser target = loadUser(req.userId());
        if (collaboratorRepo.findByInitiativeIdAndUserId(initiativeId, req.userId()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "User is already a collaborator");
        }

        InitiativeCollaborator collab = InitiativeCollaborator.builder()
                .initiative(initiative)
                .user(target)
                .accessRole(req.accessRole())
                .invitedBy(loadUser(callerId))
                .build();

        collab = collaboratorRepo.save(collab);
        return new CollaboratorDto(
                target.getId(), target.getFirstName(), target.getLastName(),
                target.getEmail(), collab.getAccessRole(), collab.getAcceptedAt());
    }

    public void removeCollaborator(UUID initiativeId, UUID userId, UUID callerId) {
        Initiative initiative = requireInitiative(initiativeId);
        requireEditor(initiative, callerId);

        InitiativeCollaborator collab = collaboratorRepo.findByInitiativeIdAndUserId(initiativeId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Collaborator not found"));
        collaboratorRepo.delete(collab);
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private Initiative requireInitiative(UUID id) {
        return initiativeRepo.findById(id)
                .filter(i -> i.getDeletedAt() == null)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private void requireEditor(Initiative initiative, UUID callerId) {
        List<InitiativeCollaborator> collabs = collaboratorRepo.findByInitiativeId(initiative.getId());
        CollaboratorSets sets = InitiativeMapper.extractCollaboratorSets(collabs);
        if (!permissionService.canEdit(callerId, initiative.getCreatedBy().getId(), sets.editorIds())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }

    private ContentRef toContentRef(Initiative i, CollaboratorSets sets) {
        return new ContentRef(
                i.getCreatedBy().getId(),
                i.getPublishedAt() != null,
                i.getVisibility(),
                i.getLevel(),
                i.getParish()  != null ? i.getParish().getId()  : null,
                i.getDiocese() != null ? i.getDiocese().getId() : null,
                i.getRegion()  != null ? i.getRegion().getId()  : null,
                sets.collaboratorIds(),
                sets.editorIds()
        );
    }

    private void saveBranches(Initiative initiative, List<UUID> branchIds) {
        for (UUID branchId : branchIds) {
            Branch b = branchRepo.findById(branchId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "Branch not found: " + branchId));
            participatingBranchRepo.save(
                    InitiativeParticipatingBranch.builder()
                            .initiative(initiative).branch(b).build());
        }
    }

    private List<UUID> resolveBranchIds(Initiative initiative, List<UUID> requested) {
        if (requested != null && !requested.isEmpty()) return requested;
        return participatingBranchRepo.findByInitiativeId(initiative.getId())
                .stream().map(b -> b.getBranch().getId()).toList();
    }

    private AppUser loadUser(UUID id) {
        return userRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }
}
