package com.acplatform.formative;

import com.acplatform.common.enums.Level;
import com.acplatform.common.enums.TextStatus;
import com.acplatform.formative.dto.CreateModuleRequest;
import com.acplatform.formative.dto.ModuleDto;
import com.acplatform.formative.dto.UpdateModuleRequest;
import com.acplatform.organization.AcGroup;
import com.acplatform.organization.AcGroupRepository;
import com.acplatform.pastoral.AcGuideModule;
import com.acplatform.pastoral.AcGuideModuleRepository;
import com.acplatform.pastoral.PastoralYear;
import com.acplatform.pastoral.PastoralYearRepository;
import com.acplatform.pastoral.dto.AcGuideModuleDto;
import com.acplatform.user.AppUser;
import com.acplatform.user.AppUserRepository;
import com.acplatform.user.PermissionService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class ModuleService {

    private final ModuleRepository        moduleRepo;
    private final AcGroupRepository       groupRepo;
    private final PastoralYearRepository  yearRepo;
    private final AcGuideModuleRepository guideModuleRepo;
    private final AppUserRepository       userRepo;
    private final PermissionService       permissionService;

    public ModuleService(ModuleRepository moduleRepo,
                         AcGroupRepository groupRepo,
                         PastoralYearRepository yearRepo,
                         AcGuideModuleRepository guideModuleRepo,
                         AppUserRepository userRepo,
                         PermissionService permissionService) {
        this.moduleRepo       = moduleRepo;
        this.groupRepo        = groupRepo;
        this.yearRepo         = yearRepo;
        this.guideModuleRepo  = guideModuleRepo;
        this.userRepo         = userRepo;
        this.permissionService = permissionService;
    }

    // -------------------------------------------------------------------------
    // Queries
    // -------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<ModuleDto> listByGroupAndYear(UUID acGroupId, UUID pastoralYearId) {
        return moduleRepo.findActiveByYearAndGroup(pastoralYearId, acGroupId)
                .stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public ModuleDto get(UUID id) {
        return toDto(requireModule(id));
    }

    // -------------------------------------------------------------------------
    // Commands
    // -------------------------------------------------------------------------

    public ModuleDto create(UUID callerId, CreateModuleRequest req) {
        AcGroup group = groupRepo.findById(req.acGroupId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "AC Group not found"));
        PastoralYear year = yearRepo.findById(req.pastoralYearId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pastoral year not found"));

        // Module belongs to a parish-level group — creator must have authoring role at that parish.
        UUID parishId = group.getParish().getId();
        if (!permissionService.canCreate(callerId, Level.PARROCCHIALE, parishId, null, null, null)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No authoring role on this parish");
        }

        AcGuideModule guideModule = resolveGuideModule(req.guideModuleId());
        AppUser caller = userRepo.getReferenceById(callerId);

        Module module = Module.builder()
                .pastoralYear(year)
                .acGroup(group)
                .title(req.title())
                .objective(req.objective())
                .objectiveStatus(TextStatus.DRAFT)
                .guideModule(guideModule)
                .startDate(req.startDate())
                .endDate(req.endDate())
                .orderIndex(req.orderIndex())
                .createdBy(caller)
                .build();

        return toDto(moduleRepo.save(module));
    }

    public ModuleDto update(UUID callerId, UUID id, UpdateModuleRequest req) {
        Module module = requireModule(id);
        requireEditRight(callerId, module);

        AcGuideModule guideModule = resolveGuideModule(req.guideModuleId());

        module.setTitle(req.title());
        module.setObjective(req.objective());
        module.setGuideModule(guideModule);
        module.setStartDate(req.startDate());
        module.setEndDate(req.endDate());
        module.setOrderIndex(req.orderIndex());

        return toDto(module);
    }

    public void delete(UUID callerId, UUID id) {
        Module module = requireModule(id);
        requireEditRight(callerId, module);
        module.setDeletedAt(OffsetDateTime.now());
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private Module requireModule(UUID id) {
        Module m = moduleRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Module not found"));
        if (m.getDeletedAt() != null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Module not found");
        }
        return m;
    }

    private void requireEditRight(UUID callerId, Module module) {
        UUID parishId = module.getAcGroup().getParish().getId();
        boolean isCreator = module.getCreatedBy() != null && module.getCreatedBy().getId().equals(callerId);
        boolean canCreate = permissionService.canCreate(callerId, Level.PARROCCHIALE, parishId, null, null, null);
        if (!isCreator && !canCreate) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No edit rights on this module");
        }
    }

    private AcGuideModule resolveGuideModule(UUID id) {
        if (id == null) return null;
        return guideModuleRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Guide module not found"));
    }

    private ModuleDto toDto(Module m) {
        AcGuideModuleDto guideModuleDto = null;
        if (m.getGuideModule() != null) {
            AcGuideModule gm = m.getGuideModule();
            guideModuleDto = new AcGuideModuleDto(
                    gm.getId(), gm.getTitle(), gm.getDescription(),
                    gm.getObjective(), gm.getBiblicalPassage(), gm.getOrderIndex()
            );
        }
        return new ModuleDto(
                m.getId(),
                m.getPastoralYear().getId(),
                m.getPastoralYear().getLabel(),
                m.getAcGroup().getId(),
                m.getAcGroup().getName(),
                m.getTitle(),
                m.getObjective(),
                m.getObjectiveStatus() != null ? m.getObjectiveStatus().name() : null,
                guideModuleDto,
                m.getStartDate(),
                m.getEndDate(),
                m.getOrderIndex()
        );
    }
}
