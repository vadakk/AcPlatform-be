package com.acplatform.organization.anagrafica;

import com.acplatform.auth.CustomUserDetails;
import com.acplatform.organization.anagrafica.dto.CreateProposalRequest;
import com.acplatform.organization.anagrafica.dto.ProposalDto;
import com.acplatform.organization.anagrafica.dto.ReviewProposalRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/proposals")
@Tag(name = "Proposals", description = "Entity (parish/diocese/region) change proposals with super-admin review")
public class EntityProposalController {

    private final EntityProposalService service;

    public EntityProposalController(EntityProposalService service) {
        this.service = service;
    }

    @Operation(summary = "Submit a new entity proposal")
    @PostMapping
    public ResponseEntity<ProposalDto> submit(
            @Valid @RequestBody CreateProposalRequest req,
            @AuthenticationPrincipal CustomUserDetails principal) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.submit(principal.getUserId(), req));
    }

    @Operation(summary = "List proposals (super-admin only)")
    @GetMapping
    public List<ProposalDto> list(
            @RequestParam(defaultValue = "PENDING") ProposalStatus status,
            @AuthenticationPrincipal CustomUserDetails principal) {
        requireSuperAdmin(principal);
        return service.list(status);
    }

    @Operation(summary = "Get a specific proposal")
    @GetMapping("/{id}")
    public ProposalDto getById(
            @PathVariable UUID id,
            @AuthenticationPrincipal CustomUserDetails principal) {
        ProposalDto dto = service.getById(id);
        // Super-admin sees all; other users see only their own proposals
        if (!principal.getUser().getIsSuperAdmin()
                && !dto.proposedById().equals(principal.getUserId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return dto;
    }

    @Operation(summary = "List my own proposals")
    @GetMapping("/mine")
    public List<ProposalDto> mine(@AuthenticationPrincipal CustomUserDetails principal) {
        return service.myProposals(principal.getUserId());
    }

    @Operation(summary = "Approve a proposal (super-admin only)")
    @PatchMapping("/{id}/approve")
    public ProposalDto approve(
            @PathVariable UUID id,
            @RequestBody(required = false) ReviewProposalRequest req,
            @AuthenticationPrincipal CustomUserDetails principal) {
        requireSuperAdmin(principal);
        return service.approve(id, req, principal.getUserId());
    }

    @Operation(summary = "Reject a proposal (super-admin only)")
    @PatchMapping("/{id}/reject")
    public ProposalDto reject(
            @PathVariable UUID id,
            @RequestBody(required = false) ReviewProposalRequest req,
            @AuthenticationPrincipal CustomUserDetails principal) {
        requireSuperAdmin(principal);
        return service.reject(id, req, principal.getUserId());
    }

    private static void requireSuperAdmin(CustomUserDetails principal) {
        if (!Boolean.TRUE.equals(principal.getUser().getIsSuperAdmin())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Super-admin required");
        }
    }
}
