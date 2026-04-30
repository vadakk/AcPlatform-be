package com.acplatform.formative;

import com.acplatform.auth.CustomUserDetails;
import com.acplatform.formative.dto.CreateMeetingRequest;
import com.acplatform.formative.dto.MeetingDto;
import com.acplatform.formative.dto.OccurrenceDto;
import com.acplatform.formative.dto.SetOverrideRequest;
import com.acplatform.formative.dto.UpdateMeetingRequest;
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
@RequestMapping("/api/v1/meetings")
@Tag(name = "Meetings", description = "Formative meeting CRUD, publication, recurrence and calendar")
public class MeetingController {

    private final MeetingService service;

    public MeetingController(MeetingService service) {
        this.service = service;
    }

    // ---- CRUD ---------------------------------------------------------------

    @Operation(summary = "Create a new meeting")
    @PostMapping
    public ResponseEntity<MeetingDto> create(
            @Valid @RequestBody CreateMeetingRequest req,
            @AuthenticationPrincipal CustomUserDetails principal) {
        MeetingDto dto = service.create(req, principal.getUserId());
        return ResponseEntity.status(HttpStatus.CREATED).body(dto);
    }

    @Operation(summary = "Get a meeting by id")
    @GetMapping("/{id}")
    public MeetingDto getById(
            @PathVariable UUID id,
            @AuthenticationPrincipal CustomUserDetails principal) {
        return service.getById(id, principal.getUserId());
    }

    @Operation(summary = "Update a meeting (partial — only non-null fields are applied)")
    @PatchMapping("/{id}")
    public MeetingDto update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateMeetingRequest req,
            @AuthenticationPrincipal CustomUserDetails principal) {
        return service.update(id, req, principal.getUserId());
    }

    @Operation(summary = "Soft-delete a meeting")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @PathVariable UUID id,
            @AuthenticationPrincipal CustomUserDetails principal) {
        service.delete(id, principal.getUserId());
    }

    // ---- Publication --------------------------------------------------------

    @Operation(summary = "Publish a meeting (sets published_at)")
    @PostMapping("/{id}/publish")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void publish(
            @PathVariable UUID id,
            @AuthenticationPrincipal CustomUserDetails principal) {
        service.publish(id, principal.getUserId());
    }

    @Operation(summary = "Unpublish a meeting (clears published_at)")
    @DeleteMapping("/{id}/publish")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unpublish(
            @PathVariable UUID id,
            @AuthenticationPrincipal CustomUserDetails principal) {
        service.unpublish(id, principal.getUserId());
    }

    // ---- Recurrence & overrides ---------------------------------------------

    @Operation(summary = "Expand recurrence occurrences in a date window")
    @GetMapping("/{id}/occurrences")
    public List<OccurrenceDto> occurrences(
            @PathVariable UUID id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @AuthenticationPrincipal CustomUserDetails principal) {
        return service.expandOccurrences(id, from, to, principal.getUserId());
    }

    @Operation(summary = "Upsert an occurrence override (cancel, reschedule, or force keep)")
    @PutMapping("/{id}/occurrences/{date}/override")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void setOverride(
            @PathVariable UUID id,
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @Valid @RequestBody SetOverrideRequest req,
            @AuthenticationPrincipal CustomUserDetails principal) {
        service.setOverride(id, date, req, principal.getUserId());
    }

    @Operation(summary = "Remove an occurrence override")
    @DeleteMapping("/{id}/occurrences/{date}/override")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeOverride(
            @PathVariable UUID id,
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @AuthenticationPrincipal CustomUserDetails principal) {
        service.removeOverride(id, date, principal.getUserId());
    }

    // ---- Calendar -----------------------------------------------------------

    @Operation(summary = "Calendar view — all accessible meetings with occurrences in a date window")
    @GetMapping("/calendar")
    public List<OccurrenceDto> calendar(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @AuthenticationPrincipal CustomUserDetails principal) {
        return service.getCalendar(from, to, principal.getUserId());
    }
}
