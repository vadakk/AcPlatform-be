package com.acplatform.pastoral;

import com.acplatform.organization.Branch;
import com.acplatform.organization.BranchRepository;
import com.acplatform.pastoral.dto.AcGuideDto;
import com.acplatform.pastoral.dto.AcGuideModuleDto;
import com.acplatform.pastoral.dto.CreateAcGuideRequest;
import com.acplatform.pastoral.dto.SaveAcGuideModuleRequest;
import com.acplatform.pastoral.dto.UpdateAcGuideRequest;
import com.acplatform.user.AppUser;
import com.acplatform.user.AppUserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class AcGuideService {

    private final AcGuideRepository       guideRepo;
    private final AcGuideModuleRepository moduleRepo;
    private final PastoralYearRepository  yearRepo;
    private final BranchRepository        branchRepo;
    private final AppUserRepository       userRepo;

    public AcGuideService(AcGuideRepository guideRepo,
                          AcGuideModuleRepository moduleRepo,
                          PastoralYearRepository yearRepo,
                          BranchRepository branchRepo,
                          AppUserRepository userRepo) {
        this.guideRepo  = guideRepo;
        this.moduleRepo = moduleRepo;
        this.yearRepo   = yearRepo;
        this.branchRepo = branchRepo;
        this.userRepo   = userRepo;
    }

    // -------------------------------------------------------------------------
    // Queries
    // -------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<AcGuideDto> listByYear(UUID pastoralYearId) {
        return guideRepo.findByPastoralYearId(pastoralYearId)
                .stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public AcGuideDto get(UUID id) {
        return toDto(requireGuide(id));
    }

    // -------------------------------------------------------------------------
    // Commands (super-admin only — enforced at controller level)
    // -------------------------------------------------------------------------

    public AcGuideDto create(UUID callerId, CreateAcGuideRequest req) {
        PastoralYear year = yearRepo.findById(req.pastoralYearId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pastoral year not found"));

        Branch branch = null;
        if (req.branchId() != null) {
            branch = branchRepo.findById(req.branchId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Branch not found"));
        }

        AppUser caller = userRepo.getReferenceById(callerId);

        AcGuide guide = AcGuide.builder()
                .pastoralYear(year)
                .branch(branch)
                .uploadedBy(caller)
                .title(req.title())
                .description(req.description())
                .objective(req.objective())
                .gospelPassage(req.gospelPassage())
                .build();

        return toDto(guideRepo.save(guide));
    }

    public AcGuideDto update(UUID id, UpdateAcGuideRequest req) {
        AcGuide guide = requireGuide(id);
        guide.setTitle(req.title());
        guide.setDescription(req.description());
        guide.setObjective(req.objective());
        guide.setGospelPassage(req.gospelPassage());
        return toDto(guide);
    }

    public void delete(UUID id) {
        AcGuide guide = requireGuide(id);
        guideRepo.delete(guide);
    }

    // -------------------------------------------------------------------------
    // Guide modules
    // -------------------------------------------------------------------------

    public AcGuideModuleDto addModule(UUID guideId, SaveAcGuideModuleRequest req) {
        AcGuide guide = requireGuide(guideId);
        AcGuideModule m = AcGuideModule.builder()
                .acGuide(guide)
                .title(req.title())
                .description(req.description())
                .objective(req.objective())
                .biblicalPassage(req.biblicalPassage())
                .orderIndex(req.orderIndex())
                .build();
        return toModuleDto(moduleRepo.save(m));
    }

    public AcGuideModuleDto updateModule(UUID guideId, UUID moduleId, SaveAcGuideModuleRequest req) {
        AcGuideModule m = requireModule(guideId, moduleId);
        m.setTitle(req.title());
        m.setDescription(req.description());
        m.setObjective(req.objective());
        m.setBiblicalPassage(req.biblicalPassage());
        m.setOrderIndex(req.orderIndex());
        return toModuleDto(m);
    }

    public void deleteModule(UUID guideId, UUID moduleId) {
        AcGuideModule m = requireModule(guideId, moduleId);
        moduleRepo.delete(m);
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private AcGuide requireGuide(UUID id) {
        return guideRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "AC Guide not found"));
    }

    private AcGuideModule requireModule(UUID guideId, UUID moduleId) {
        AcGuideModule m = moduleRepo.findById(moduleId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Guide module not found"));
        if (!m.getAcGuide().getId().equals(guideId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Guide module not found");
        }
        return m;
    }

    private AcGuideDto toDto(AcGuide g) {
        List<AcGuideModuleDto> modules = g.getModules().stream().map(this::toModuleDto).toList();
        return new AcGuideDto(
                g.getId(),
                g.getPastoralYear().getId(),
                g.getPastoralYear().getLabel(),
                g.getBranch() != null ? g.getBranch().getId() : null,
                g.getBranch() != null ? g.getBranch().getLabel() : null,
                g.getTitle(),
                g.getDescription(),
                g.getObjective(),
                g.getGospelPassage(),
                modules
        );
    }

    public AcGuideModuleDto toModuleDto(AcGuideModule m) {
        return new AcGuideModuleDto(
                m.getId(),
                m.getTitle(),
                m.getDescription(),
                m.getObjective(),
                m.getBiblicalPassage(),
                m.getOrderIndex()
        );
    }
}
