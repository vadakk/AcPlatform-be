package com.acplatform.pastoral;

import com.acplatform.auth.CustomUserDetails;
import com.acplatform.pastoral.dto.AcGuideDto;
import com.acplatform.pastoral.dto.AcGuideModuleDto;
import com.acplatform.pastoral.dto.CreateAcGuideRequest;
import com.acplatform.pastoral.dto.SaveAcGuideModuleRequest;
import com.acplatform.pastoral.dto.UpdateAcGuideRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/ac-guides")
public class AcGuideController {

    private final AcGuideService service;

    public AcGuideController(AcGuideService service) {
        this.service = service;
    }

    @GetMapping
    public List<AcGuideDto> list(@RequestParam UUID pastoralYearId) {
        return service.listByYear(pastoralYearId);
    }

    @GetMapping("/{id}")
    public AcGuideDto get(@PathVariable UUID id) {
        return service.get(id);
    }

    @PostMapping
    public ResponseEntity<AcGuideDto> create(@Valid @RequestBody CreateAcGuideRequest req,
                                             @AuthenticationPrincipal CustomUserDetails principal) {
        requireSuperAdmin(principal);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.create(principal.getUserId(), req));
    }

    @PutMapping("/{id}")
    public AcGuideDto update(@PathVariable UUID id,
                             @Valid @RequestBody UpdateAcGuideRequest req,
                             @AuthenticationPrincipal CustomUserDetails principal) {
        requireSuperAdmin(principal);
        return service.update(id, req);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id,
                                       @AuthenticationPrincipal CustomUserDetails principal) {
        requireSuperAdmin(principal);
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    // -------------------------------------------------------------------------
    // Guide modules
    // -------------------------------------------------------------------------

    @PostMapping("/{id}/modules")
    public ResponseEntity<AcGuideModuleDto> addModule(@PathVariable UUID id,
                                                      @Valid @RequestBody SaveAcGuideModuleRequest req,
                                                      @AuthenticationPrincipal CustomUserDetails principal) {
        requireSuperAdmin(principal);
        return ResponseEntity.status(HttpStatus.CREATED).body(service.addModule(id, req));
    }

    @PutMapping("/{id}/modules/{moduleId}")
    public AcGuideModuleDto updateModule(@PathVariable UUID id,
                                         @PathVariable UUID moduleId,
                                         @Valid @RequestBody SaveAcGuideModuleRequest req,
                                         @AuthenticationPrincipal CustomUserDetails principal) {
        requireSuperAdmin(principal);
        return service.updateModule(id, moduleId, req);
    }

    @DeleteMapping("/{id}/modules/{moduleId}")
    public ResponseEntity<Void> deleteModule(@PathVariable UUID id,
                                              @PathVariable UUID moduleId,
                                              @AuthenticationPrincipal CustomUserDetails principal) {
        requireSuperAdmin(principal);
        service.deleteModule(id, moduleId);
        return ResponseEntity.noContent().build();
    }

    // -------------------------------------------------------------------------

    private void requireSuperAdmin(CustomUserDetails principal) {
        if (!Boolean.TRUE.equals(principal.getUser().getIsSuperAdmin())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Super-admin required");
        }
    }
}
