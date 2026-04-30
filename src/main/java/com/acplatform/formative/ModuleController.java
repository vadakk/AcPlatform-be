package com.acplatform.formative;

import com.acplatform.auth.CustomUserDetails;
import com.acplatform.formative.dto.CreateModuleRequest;
import com.acplatform.formative.dto.ModuleDto;
import com.acplatform.formative.dto.UpdateModuleRequest;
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

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/modules")
public class ModuleController {

    private final ModuleService service;

    public ModuleController(ModuleService service) {
        this.service = service;
    }

    @GetMapping
    public List<ModuleDto> list(@RequestParam UUID acGroupId,
                                @RequestParam UUID pastoralYearId) {
        return service.listByGroupAndYear(acGroupId, pastoralYearId);
    }

    @GetMapping("/{id}")
    public ModuleDto get(@PathVariable UUID id) {
        return service.get(id);
    }

    @PostMapping
    public ResponseEntity<ModuleDto> create(@Valid @RequestBody CreateModuleRequest req,
                                            @AuthenticationPrincipal CustomUserDetails principal) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.create(principal.getUserId(), req));
    }

    @PutMapping("/{id}")
    public ModuleDto update(@PathVariable UUID id,
                            @Valid @RequestBody UpdateModuleRequest req,
                            @AuthenticationPrincipal CustomUserDetails principal) {
        return service.update(principal.getUserId(), id, req);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id,
                                       @AuthenticationPrincipal CustomUserDetails principal) {
        service.delete(principal.getUserId(), id);
        return ResponseEntity.noContent().build();
    }
}
