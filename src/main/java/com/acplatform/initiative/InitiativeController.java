package com.acplatform.initiative;

import com.acplatform.auth.CustomUserDetails;
import com.acplatform.formative.dto.CollaboratorDto;
import com.acplatform.formative.dto.MeetingDto;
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
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/initiatives")
@Tag(name = "Initiatives", description = "Initiative CRUD, schedule (meetings + slots), publication and calendar")
public class InitiativeController {

    private final InitiativeService service;

    public InitiativeController(InitiativeService service) {
        this.service = service;
    }

    // ---- CRUD ---------------------------------------------------------------

    @Operation(summary = "Create a new initiative")
    @PostMapping
    public ResponseEntity<InitiativeDto> create(
            @Valid @RequestBody CreateInitiativeRequest req,
            @AuthenticationPrincipal CustomUserDetails principal) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.create(req, principal.getUserId()));
    }

    @Operation(summary = "Get an initiative by id")
    @GetMapping("/{id}")
    public InitiativeDto getById(
            @PathVariable UUID id,
            @AuthenticationPrincipal CustomUserDetails principal) {
        return service.getById(id, principal.getUserId());
    }

    @Operation(summary = "Update an initiative")
    @PutMapping("/{id}")
    public InitiativeDto update(
            @PathVariable UUID id,
            @RequestBody UpdateInitiativeRequest req,
            @AuthenticationPrincipal CustomUserDetails principal) {
        return service.update(id, req, principal.getUserId());
    }

    @Operation(summary = "Soft-delete an initiative")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @PathVariable UUID id,
            @AuthenticationPrincipal CustomUserDetails principal) {
        service.delete(id, principal.getUserId());
    }

    // ---- Publication --------------------------------------------------------

    @Operation(summary = "Publish an initiative")
    @PatchMapping("/{id}/publish")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void publish(
            @PathVariable UUID id,
            @AuthenticationPrincipal CustomUserDetails principal) {
        service.publish(id, principal.getUserId());
    }

    @Operation(summary = "Unpublish an initiative (back to draft)")
    @PatchMapping("/{id}/unpublish")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unpublish(
            @PathVariable UUID id,
            @AuthenticationPrincipal CustomUserDetails principal) {
        service.unpublish(id, principal.getUserId());
    }

    // ---- Schedule: meetings -------------------------------------------------

    @Operation(summary = "Add a structured meeting to an initiative")
    @PostMapping("/{id}/meetings")
    public ResponseEntity<MeetingDto> addMeeting(
            @PathVariable UUID id,
            @Valid @RequestBody CreateInitiativeMeetingRequest req,
            @AuthenticationPrincipal CustomUserDetails principal) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.addMeeting(id, req, principal.getUserId()));
    }

    @Operation(summary = "Remove a meeting from an initiative")
    @DeleteMapping("/{id}/meetings/{meetingId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeMeeting(
            @PathVariable UUID id,
            @PathVariable UUID meetingId,
            @AuthenticationPrincipal CustomUserDetails principal) {
        service.removeMeeting(id, meetingId, principal.getUserId());
    }

    // ---- Schedule: slots ----------------------------------------------------

    @Operation(summary = "Add a simple slot to an initiative (meal, mass, etc.)")
    @PostMapping("/{id}/slots")
    public ResponseEntity<InitiativeSlotDto> addSlot(
            @PathVariable UUID id,
            @Valid @RequestBody CreateSlotRequest req,
            @AuthenticationPrincipal CustomUserDetails principal) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.addSlot(id, req, principal.getUserId()));
    }

    @Operation(summary = "Update a slot")
    @PutMapping("/{id}/slots/{slotId}")
    public InitiativeSlotDto updateSlot(
            @PathVariable UUID id,
            @PathVariable UUID slotId,
            @RequestBody UpdateSlotRequest req,
            @AuthenticationPrincipal CustomUserDetails principal) {
        return service.updateSlot(id, slotId, req, principal.getUserId());
    }

    @Operation(summary = "Remove a slot")
    @DeleteMapping("/{id}/slots/{slotId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeSlot(
            @PathVariable UUID id,
            @PathVariable UUID slotId,
            @AuthenticationPrincipal CustomUserDetails principal) {
        service.removeSlot(id, slotId, principal.getUserId());
    }

    // ---- Full schedule ------------------------------------------------------

    @Operation(summary = "Get the full internal schedule of an initiative (meetings + slots)")
    @GetMapping("/{id}/schedule")
    public InitiativeScheduleDto getSchedule(
            @PathVariable UUID id,
            @AuthenticationPrincipal CustomUserDetails principal) {
        return service.getSchedule(id, principal.getUserId());
    }

    // ---- Calendar -----------------------------------------------------------

    @Operation(summary = "General calendar: published initiatives in a date range (one block each)")
    @GetMapping("/calendar")
    public List<InitiativeSummaryDto> getCalendar(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @AuthenticationPrincipal CustomUserDetails principal) {
        return service.getCalendar(from, to, principal.getUserId());
    }

    // ---- Collaborators ------------------------------------------------------

    @Operation(summary = "Add a collaborator to an initiative")
    @PostMapping("/{id}/collaborators")
    public ResponseEntity<CollaboratorDto> addCollaborator(
            @PathVariable UUID id,
            @Valid @RequestBody AddCollaboratorRequest req,
            @AuthenticationPrincipal CustomUserDetails principal) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.addCollaborator(id, req, principal.getUserId()));
    }

    @Operation(summary = "Remove a collaborator from an initiative")
    @DeleteMapping("/{id}/collaborators/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeCollaborator(
            @PathVariable UUID id,
            @PathVariable UUID userId,
            @AuthenticationPrincipal CustomUserDetails principal) {
        service.removeCollaborator(id, userId, principal.getUserId());
    }
}
