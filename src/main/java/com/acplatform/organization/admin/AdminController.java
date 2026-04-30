package com.acplatform.organization.admin;

import com.acplatform.auth.CustomUserDetails;
import com.acplatform.common.enums.Level;
import com.acplatform.organization.admin.dto.AssignRoleRequest;
import com.acplatform.organization.admin.dto.UserRoleDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin")
@Tag(name = "Admin", description = "Member roster and role management for AMMINISTRATORE users")
public class AdminController {

    private final AdminService service;

    public AdminController(AdminService service) {
        this.service = service;
    }

    @Operation(summary = "List active members of an entity")
    @GetMapping("/members")
    public List<UserRoleDto> listMembers(
            @RequestParam Level level,
            @RequestParam(required = false) UUID entityId,
            @AuthenticationPrincipal CustomUserDetails principal) {
        return service.listMembers(principal.getUserId(), level, entityId);
    }

    @Operation(summary = "Assign a role to a user on an entity")
    @PostMapping("/roles")
    public ResponseEntity<UserRoleDto> assignRole(
            @Valid @RequestBody AssignRoleRequest req,
            @AuthenticationPrincipal CustomUserDetails principal) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.assignRole(principal.getUserId(), req));
    }

    @Operation(summary = "Revoke a specific role by its id")
    @DeleteMapping("/roles/{roleId}")
    public ResponseEntity<Void> revokeRole(
            @PathVariable UUID roleId,
            @AuthenticationPrincipal CustomUserDetails principal) {
        service.revokeRole(principal.getUserId(), roleId);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Remove all active roles of a user from an entity")
    @DeleteMapping("/members")
    public ResponseEntity<Void> removeMember(
            @RequestParam Level level,
            @RequestParam(required = false) UUID entityId,
            @RequestParam UUID userId,
            @AuthenticationPrincipal CustomUserDetails principal) {
        service.removeMember(principal.getUserId(), level, entityId, userId);
        return ResponseEntity.noContent().build();
    }
}
