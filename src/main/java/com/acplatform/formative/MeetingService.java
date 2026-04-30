package com.acplatform.formative;

import com.acplatform.common.ContentRef;
import com.acplatform.common.ItalianHolidayCalendar;
import com.acplatform.common.enums.OverrideKind;
import com.acplatform.common.enums.Recurrence;
import com.acplatform.common.enums.TextStatus;
import com.acplatform.formative.MeetingMapper.CollaboratorSets;
import com.acplatform.formative.dto.CreateMeetingRequest;
import com.acplatform.formative.dto.MeetingDto;
import com.acplatform.formative.dto.OccurrenceDto;
import com.acplatform.formative.dto.SetOverrideRequest;
import com.acplatform.formative.dto.UpdateMeetingRequest;
import com.acplatform.organization.Branch;
import com.acplatform.organization.BranchRepository;
import com.acplatform.organization.DioceseRepository;
import com.acplatform.organization.ParishRepository;
import com.acplatform.organization.RegionRepository;
import com.acplatform.user.AppUser;
import com.acplatform.user.AppUserRepository;
import com.acplatform.user.PermissionService;
import com.acplatform.user.UserReachService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional
public class MeetingService {

    private final MeetingRepository            meetingRepo;
    private final MeetingBranchRepository      branchRepo;
    private final MeetingCollaboratorRepository collaboratorRepo;
    private final MeetingOccurrenceOverrideRepository overrideRepo;
    private final ModuleRepository             moduleRepo;
    private final ParishRepository             parishRepo;
    private final DioceseRepository            dioceseRepo;
    private final RegionRepository             regionRepo;
    private final BranchRepository             organizationBranchRepo;
    private final AppUserRepository            userRepo;
    private final PermissionService            permissionService;
    private final UserReachService             reachService;
    private final MeetingMapper                mapper;

    public MeetingService(MeetingRepository meetingRepo,
                          MeetingBranchRepository branchRepo,
                          MeetingCollaboratorRepository collaboratorRepo,
                          MeetingOccurrenceOverrideRepository overrideRepo,
                          ModuleRepository moduleRepo,
                          ParishRepository parishRepo,
                          DioceseRepository dioceseRepo,
                          RegionRepository regionRepo,
                          BranchRepository organizationBranchRepo,
                          AppUserRepository userRepo,
                          PermissionService permissionService,
                          UserReachService reachService,
                          MeetingMapper mapper) {
        this.meetingRepo            = meetingRepo;
        this.branchRepo             = branchRepo;
        this.collaboratorRepo       = collaboratorRepo;
        this.overrideRepo           = overrideRepo;
        this.moduleRepo             = moduleRepo;
        this.parishRepo             = parishRepo;
        this.dioceseRepo            = dioceseRepo;
        this.regionRepo             = regionRepo;
        this.organizationBranchRepo = organizationBranchRepo;
        this.userRepo               = userRepo;
        this.permissionService      = permissionService;
        this.reachService           = reachService;
        this.mapper                 = mapper;
    }

    // -------------------------------------------------------------------------
    // Create
    // -------------------------------------------------------------------------

    public MeetingDto create(CreateMeetingRequest req, UUID callerId) {
        boolean canCreate = permissionService.canCreate(
                callerId, req.level(),
                req.parishId(), req.dioceseId(), req.regionId(),
                req.branchIds());
        if (!canCreate) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "No authoring role at the requested level and entity");
        }

        AppUser creator = userRef(callerId);

        Meeting meeting = Meeting.builder()
                .level(req.level())
                .parish(req.parishId()  != null ? parishRef(req.parishId())   : null)
                .diocese(req.dioceseId() != null ? dioceseRef(req.dioceseId()) : null)
                .region(req.regionId()  != null ? regionRef(req.regionId())   : null)
                .module(req.moduleId()  != null ? moduleRef(req.moduleId())   : null)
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
                .recurrence(req.recurrence())
                .recurrenceUntil(req.recurrenceUntil())
                .createdBy(creator)
                .build();

        meeting = meetingRepo.save(meeting);

        saveBranches(meeting, req.branchIds());

        List<MeetingBranch> branches      = branchRepo.findByMeetingId(meeting.getId());
        List<MeetingCollaborator> collabs = List.of();
        return mapper.toDto(meeting, branches, collabs, true);
    }

    // -------------------------------------------------------------------------
    // Read
    // -------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public MeetingDto getById(UUID meetingId, UUID callerId) {
        Meeting meeting = requireMeeting(meetingId);
        List<MeetingCollaborator> collabs = collaboratorRepo.findByMeetingId(meetingId);
        CollaboratorSets sets = MeetingMapper.extractCollaboratorSets(collabs);

        ContentRef ref = toContentRef(meeting, sets);
        var reach = reachService.computeReach(callerId);

        if (!permissionService.canRead(reach, callerId, ref)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        boolean showDetails = permissionService.canSeeDetails(reach, callerId, ref);

        List<MeetingBranch> branches = branchRepo.findByMeetingId(meetingId);
        return mapper.toDto(meeting, branches, collabs, showDetails);
    }

    // -------------------------------------------------------------------------
    // Update
    // -------------------------------------------------------------------------

    public MeetingDto update(UUID meetingId, UpdateMeetingRequest req, UUID callerId) {
        Meeting meeting = requireMeeting(meetingId);
        List<MeetingCollaborator> collabs = collaboratorRepo.findByMeetingId(meetingId);
        CollaboratorSets sets = MeetingMapper.extractCollaboratorSets(collabs);

        if (!permissionService.canEdit(callerId, meeting.getCreatedBy().getId(), sets.editorIds())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        if (req.title()               != null) meeting.setTitle(req.title());
        if (req.objective()           != null) meeting.setObjective(req.objective());
        if (req.gospelPassage()       != null) meeting.setGospelPassage(req.gospelPassage());
        if (req.gospelText()          != null) meeting.setGospelText(req.gospelText());
        if (req.activityDescription() != null) meeting.setActivityDescription(req.activityDescription());
        if (req.description()         != null) meeting.setDescription(req.description());
        if (req.visibility()          != null) meeting.setVisibility(req.visibility());
        if (req.moduleId()            != null) meeting.setModule(moduleRef(req.moduleId()));
        if (req.scheduledAt()         != null) meeting.setScheduledAt(req.scheduledAt());
        if (req.durationMinutes()     != null) meeting.setDurationMinutes(req.durationMinutes());
        if (req.recurrence()          != null) meeting.setRecurrence(req.recurrence());
        if (req.recurrenceUntil()     != null) meeting.setRecurrenceUntil(req.recurrenceUntil());

        if (req.branchIds() != null && !req.branchIds().isEmpty()) {
            branchRepo.deleteByMeetingId(meetingId);
            saveBranches(meeting, req.branchIds());
        }

        meeting = meetingRepo.save(meeting);
        List<MeetingBranch> branches = branchRepo.findByMeetingId(meetingId);
        return mapper.toDto(meeting, branches, collabs, true);
    }

    // -------------------------------------------------------------------------
    // Delete
    // -------------------------------------------------------------------------

    public void delete(UUID meetingId, UUID callerId) {
        Meeting meeting = requireMeeting(meetingId);
        List<MeetingCollaborator> collabs = collaboratorRepo.findByMeetingId(meetingId);
        CollaboratorSets sets = MeetingMapper.extractCollaboratorSets(collabs);

        if (!permissionService.canEdit(callerId, meeting.getCreatedBy().getId(), sets.editorIds())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        meeting.setDeletedAt(OffsetDateTime.now());
        meetingRepo.save(meeting);
    }

    // -------------------------------------------------------------------------
    // Publish / Unpublish
    // -------------------------------------------------------------------------

    public void publish(UUID meetingId, UUID callerId) {
        Meeting meeting = requireMeeting(meetingId);
        requireEditor(meeting, callerId);
        if (meeting.getPublishedAt() == null) {
            meeting.setPublishedAt(OffsetDateTime.now());
            meetingRepo.save(meeting);
        }
    }

    public void unpublish(UUID meetingId, UUID callerId) {
        Meeting meeting = requireMeeting(meetingId);
        requireEditor(meeting, callerId);
        if (meeting.getPublishedAt() != null) {
            meeting.setPublishedAt(null);
            meetingRepo.save(meeting);
        }
    }

    // -------------------------------------------------------------------------
    // Recurrence expansion
    // -------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<OccurrenceDto> expandOccurrences(UUID meetingId, LocalDate from, LocalDate to,
                                                   UUID callerId) {
        Meeting meeting = requireMeeting(meetingId);
        List<MeetingCollaborator> collabs = collaboratorRepo.findByMeetingId(meetingId);
        CollaboratorSets sets = MeetingMapper.extractCollaboratorSets(collabs);

        ContentRef ref = toContentRef(meeting, sets);
        var reach = reachService.computeReach(callerId);
        if (!permissionService.canRead(reach, callerId, ref)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }

        List<MeetingOccurrenceOverride> overrides =
                overrideRepo.findByMeetingIdAndOriginalDateBetween(meetingId, from, to);

        return expandOccurrences(meeting, from, to, overrides);
    }

    // -------------------------------------------------------------------------
    // Override management
    // -------------------------------------------------------------------------

    public void setOverride(UUID meetingId, LocalDate originalDate,
                             SetOverrideRequest req, UUID callerId) {
        Meeting meeting = requireMeeting(meetingId);
        requireEditor(meeting, callerId);

        MeetingOccurrenceOverride override = overrideRepo
                .findByMeetingIdAndOriginalDate(meetingId, originalDate)
                .orElseGet(() -> MeetingOccurrenceOverride.builder()
                        .meeting(meeting)
                        .originalDate(originalDate)
                        .createdBy(userRef(callerId))
                        .build());

        override.setOverrideKind(req.kind());
        override.setNewDate(req.newDate());
        override.setNewStartTime(req.newStartTime());
        override.setNewEndTime(req.newEndTime());
        override.setNote(req.note());
        overrideRepo.save(override);
    }

    public void removeOverride(UUID meetingId, LocalDate originalDate, UUID callerId) {
        Meeting meeting = requireMeeting(meetingId);
        requireEditor(meeting, callerId);

        overrideRepo.findByMeetingIdAndOriginalDate(meetingId, originalDate)
                .ifPresent(overrideRepo::delete);
    }

    // -------------------------------------------------------------------------
    // Calendar view
    // -------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<OccurrenceDto> getCalendar(LocalDate from, LocalDate to, UUID callerId) {
        OffsetDateTime fromDt = from.atStartOfDay().atOffset(ZoneOffset.UTC);
        OffsetDateTime toDt   = to.plusDays(1).atStartOfDay().atOffset(ZoneOffset.UTC);

        var reach = reachService.computeReach(callerId);
        List<Meeting> meetings = meetingRepo.findActiveForCalendar(from, fromDt, toDt);

        List<OccurrenceDto> result = new ArrayList<>();
        for (Meeting meeting : meetings) {
            List<MeetingCollaborator> collabs = collaboratorRepo.findByMeetingId(meeting.getId());
            CollaboratorSets sets = MeetingMapper.extractCollaboratorSets(collabs);
            ContentRef ref = toContentRef(meeting, sets);

            if (!permissionService.canRead(reach, callerId, ref)) continue;

            List<MeetingOccurrenceOverride> overrides =
                    overrideRepo.findByMeetingIdAndOriginalDateBetween(meeting.getId(), from, to);

            result.addAll(expandOccurrences(meeting, from, to, overrides));
        }
        return result;
    }

    // -------------------------------------------------------------------------
    // Recurrence expansion logic
    // -------------------------------------------------------------------------

    private List<OccurrenceDto> expandOccurrences(Meeting meeting, LocalDate from, LocalDate to,
                                                    List<MeetingOccurrenceOverride> overrides) {
        Map<LocalDate, MeetingOccurrenceOverride> overrideMap = overrides.stream()
                .collect(Collectors.toMap(MeetingOccurrenceOverride::getOriginalDate, o -> o));

        LocalDate start    = meeting.getScheduledAt().toLocalDate();
        LocalTime baseStart = meeting.getScheduledAt().toLocalTime();
        LocalTime baseEnd   = meeting.getDurationMinutes() != null
                ? baseStart.plusMinutes(meeting.getDurationMinutes()) : null;

        List<OccurrenceDto> result = new ArrayList<>();

        if (meeting.getRecurrence() == Recurrence.UNA_TANTUM) {
            addOccurrence(result, meeting, start, baseStart, baseEnd, overrideMap, from, to);
            return result;
        }

        LocalDate until  = meeting.getRecurrenceUntil() != null ? meeting.getRecurrenceUntil() : to;
        LocalDate cursor = start;
        while (!cursor.isAfter(until) && !cursor.isAfter(to)) {
            addOccurrence(result, meeting, cursor, baseStart, baseEnd, overrideMap, from, to);
            cursor = advance(meeting.getRecurrence(), cursor);
        }
        return result;
    }

    private void addOccurrence(List<OccurrenceDto> result, Meeting meeting,
                                LocalDate date, LocalTime baseStart, LocalTime baseEnd,
                                Map<LocalDate, MeetingOccurrenceOverride> overrideMap,
                                LocalDate from, LocalDate to) {
        MeetingOccurrenceOverride ov = overrideMap.get(date);

        if (ov != null && ov.getOverrideKind() == OverrideKind.CANCELLED) return;

        if (ov != null && ov.getOverrideKind() == OverrideKind.RESCHEDULED) {
            LocalDate newDate = ov.getNewDate() != null ? ov.getNewDate() : date;
            // Rescheduled occurrence appears on its new date; include only if new date is in range
            if (!newDate.isBefore(from) && !newDate.isAfter(to)) {
                LocalTime st = ov.getNewStartTime() != null ? ov.getNewStartTime() : baseStart;
                LocalTime et = ov.getNewEndTime()   != null ? ov.getNewEndTime()   : baseEnd;
                result.add(mapper.toOccurrenceDto(meeting, newDate, st, et, OverrideKind.RESCHEDULED));
            }
            return;
        }

        if (ov != null && ov.getOverrideKind() == OverrideKind.KEEP_DESPITE_HOLIDAY) {
            if (!date.isBefore(from) && !date.isAfter(to)) {
                result.add(mapper.toOccurrenceDto(meeting, date, baseStart, baseEnd,
                        OverrideKind.KEEP_DESPITE_HOLIDAY));
            }
            return;
        }

        // Normal occurrence — skip if it is an Italian holiday
        if (ItalianHolidayCalendar.isHoliday(date)) return;

        if (!date.isBefore(from) && !date.isAfter(to)) {
            result.add(mapper.toOccurrenceDto(meeting, date, baseStart, baseEnd, null));
        }
    }

    private static LocalDate advance(Recurrence recurrence, LocalDate date) {
        return switch (recurrence) {
            case SETTIMANALE  -> date.plusWeeks(1);
            case QUINDICINALE -> date.plusWeeks(2);
            case MENSILE      -> date.plusMonths(1);
            case UNA_TANTUM   -> date.plusYears(999); // should never be called
        };
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private Meeting requireMeeting(UUID meetingId) {
        return meetingRepo.findById(meetingId)
                .filter(m -> m.getDeletedAt() == null)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private void requireEditor(Meeting meeting, UUID callerId) {
        List<MeetingCollaborator> collabs = collaboratorRepo.findByMeetingId(meeting.getId());
        CollaboratorSets sets = MeetingMapper.extractCollaboratorSets(collabs);
        if (!permissionService.canEdit(callerId, meeting.getCreatedBy().getId(), sets.editorIds())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }

    private ContentRef toContentRef(Meeting meeting, CollaboratorSets sets) {
        return new ContentRef(
                meeting.getCreatedBy().getId(),
                meeting.getPublishedAt() != null,
                meeting.getVisibility(),
                meeting.getLevel(),
                meeting.getParish()  != null ? meeting.getParish().getId()  : null,
                meeting.getDiocese() != null ? meeting.getDiocese().getId() : null,
                meeting.getRegion()  != null ? meeting.getRegion().getId()  : null,
                sets.collaboratorIds(),
                sets.editorIds()
        );
    }

    private void saveBranches(Meeting meeting, List<UUID> branchIds) {
        for (UUID branchId : branchIds) {
            Branch b = organizationBranchRepo.findById(branchId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "Branch not found: " + branchId));
            branchRepo.save(MeetingBranch.builder().meeting(meeting).branch(b).build());
        }
    }

    private AppUser userRef(UUID id) {
        return userRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private com.acplatform.organization.Parish parishRef(UUID id) {
        return parishRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Parish not found: " + id));
    }

    private com.acplatform.organization.Diocese dioceseRef(UUID id) {
        return dioceseRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Diocese not found: " + id));
    }

    private com.acplatform.organization.Region regionRef(UUID id) {
        return regionRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Region not found: " + id));
    }

    private com.acplatform.formative.Module moduleRef(UUID id) {
        return moduleRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Module not found: " + id));
    }
}
