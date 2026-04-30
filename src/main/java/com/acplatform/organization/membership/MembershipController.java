package com.acplatform.organization.membership;

import com.acplatform.auth.CustomUserDetails;
import com.acplatform.organization.admin.dto.UserRoleDto;
import com.acplatform.organization.membership.dto.JoinEntityRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/memberships")
@Tag(name = "Memberships", description = "Self-registration to a parish/diocese/region/national entity")
public class MembershipController {

    private final MembershipService service;

    public MembershipController(MembershipService service) {
        this.service = service;
    }

    @Operation(summary = "Join an entity — grants MEMBRO (or AMMINISTRATORE if entity has no members yet)")
    @PostMapping
    public ResponseEntity<UserRoleDto> join(
            @Valid @RequestBody JoinEntityRequest req,
            @AuthenticationPrincipal CustomUserDetails principal) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.join(principal.getUserId(), req));
    }
}
