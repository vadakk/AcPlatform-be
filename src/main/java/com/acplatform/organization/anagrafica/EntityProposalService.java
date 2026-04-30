package com.acplatform.organization.anagrafica;

import com.acplatform.common.enums.Level;
import com.acplatform.organization.Diocese;
import com.acplatform.organization.DioceseRepository;
import com.acplatform.organization.Parish;
import com.acplatform.organization.ParishRepository;
import com.acplatform.organization.Region;
import com.acplatform.organization.RegionRepository;
import com.acplatform.organization.anagrafica.dto.CreateProposalRequest;
import com.acplatform.organization.anagrafica.dto.ProposalDto;
import com.acplatform.organization.anagrafica.dto.ReviewProposalRequest;
import com.acplatform.user.AppUser;
import com.acplatform.user.AppUserRepository;
import com.acplatform.user.Role;
import com.acplatform.user.UserRole;
import com.acplatform.user.UserRoleRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@Transactional
public class EntityProposalService {

    private final EntityProposalRepository proposalRepo;
    private final AppUserRepository        userRepo;
    private final ParishRepository         parishRepo;
    private final DioceseRepository        dioceseRepo;
    private final RegionRepository         regionRepo;
    private final UserRoleRepository       roleRepo;
    private final ObjectMapper             objectMapper;

    public EntityProposalService(EntityProposalRepository proposalRepo,
                                  AppUserRepository userRepo,
                                  ParishRepository parishRepo,
                                  DioceseRepository dioceseRepo,
                                  RegionRepository regionRepo,
                                  UserRoleRepository roleRepo,
                                  ObjectMapper objectMapper) {
        this.proposalRepo = proposalRepo;
        this.userRepo     = userRepo;
        this.parishRepo   = parishRepo;
        this.dioceseRepo  = dioceseRepo;
        this.regionRepo   = regionRepo;
        this.roleRepo     = roleRepo;
        this.objectMapper = objectMapper;
    }

    // -------------------------------------------------------------------------

    public ProposalDto submit(UUID userId, CreateProposalRequest req) {
        validateTargetConstraint(req);
        AppUser proposer = loadUser(userId);
        EntityProposal proposal = EntityProposal.builder()
                .proposedBy(proposer)
                .entityType(req.entityType())
                .operation(req.operation())
                .targetId(req.targetId())
                .payload(req.payload())
                .status(ProposalStatus.PENDING)
                .build();
        return toDto(proposalRepo.save(proposal));
    }

    @Transactional(readOnly = true)
    public List<ProposalDto> list(ProposalStatus status) {
        return proposalRepo.findByStatusOrderByCreatedAtAsc(status)
                .stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public ProposalDto getById(UUID id) {
        return toDto(load(id));
    }

    @Transactional(readOnly = true)
    public List<ProposalDto> myProposals(UUID userId) {
        return proposalRepo.findByProposedByIdOrderByCreatedAtDesc(userId)
                .stream().map(this::toDto).toList();
    }

    public ProposalDto approve(UUID id, ReviewProposalRequest req, UUID reviewerId) {
        EntityProposal proposal = loadPending(id);
        AppUser reviewer = loadUser(reviewerId);

        applyChange(proposal);

        proposal.setStatus(ProposalStatus.APPROVED);
        proposal.setReviewedBy(reviewer);
        proposal.setReviewedAt(OffsetDateTime.now());
        proposal.setReviewNote(req != null ? req.reviewNote() : null);
        return toDto(proposalRepo.save(proposal));
    }

    public ProposalDto reject(UUID id, ReviewProposalRequest req, UUID reviewerId) {
        EntityProposal proposal = loadPending(id);
        AppUser reviewer = loadUser(reviewerId);

        proposal.setStatus(ProposalStatus.REJECTED);
        proposal.setReviewedBy(reviewer);
        proposal.setReviewedAt(OffsetDateTime.now());
        proposal.setReviewNote(req != null ? req.reviewNote() : null);
        return toDto(proposalRepo.save(proposal));
    }

    // -------------------------------------------------------------------------
    // Change application logic

    private void applyChange(EntityProposal proposal) {
        Map<String, Object> data = parsePayload(proposal.getPayload());
        switch (proposal.getOperation()) {
            case CREATE -> applyCreate(proposal, data);
            case UPDATE -> applyUpdate(proposal, data);
            case DELETE -> applyDelete(proposal);
        }
    }

    private void applyCreate(EntityProposal proposal, Map<String, Object> data) {
        UUID newEntityId = switch (proposal.getEntityType()) {
            case PARISH  -> createParish(data).getId();
            case DIOCESE -> createDiocese(data).getId();
            case REGION  -> createRegion(data).getId();
        };
        grantAdminRole(proposal.getProposedBy(), proposal.getEntityType(), newEntityId);
    }

    private Parish createParish(Map<String, Object> data) {
        UUID dioceseId = UUID.fromString((String) data.get("dioceseId"));
        Diocese diocese = dioceseRepo.findById(dioceseId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                        "Diocese not found: " + dioceseId));
        Parish parish = Parish.builder()
                .diocese(diocese)
                .name(requireString(data, "name"))
                .city((String) data.get("city"))
                .address((String) data.get("address"))
                .build();
        return parishRepo.save(parish);
    }

    private Diocese createDiocese(Map<String, Object> data) {
        UUID regionId = UUID.fromString((String) data.get("regionId"));
        Region region = regionRepo.findById(regionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                        "Region not found: " + regionId));
        Diocese diocese = Diocese.builder()
                .region(region)
                .name(requireString(data, "name"))
                .code((String) data.get("code"))
                .build();
        return dioceseRepo.save(diocese);
    }

    private Region createRegion(Map<String, Object> data) {
        Region region = Region.builder()
                .name(requireString(data, "name"))
                .code((String) data.get("code"))
                .build();
        return regionRepo.save(region);
    }

    private void applyUpdate(EntityProposal proposal, Map<String, Object> data) {
        UUID targetId = proposal.getTargetId();
        switch (proposal.getEntityType()) {
            case PARISH -> {
                Parish p = parishRepo.findById(targetId)
                        .orElseThrow(() -> notFound("Parish", targetId));
                if (data.containsKey("name"))    p.setName((String) data.get("name"));
                if (data.containsKey("city"))    p.setCity((String) data.get("city"));
                if (data.containsKey("address")) p.setAddress((String) data.get("address"));
                parishRepo.save(p);
            }
            case DIOCESE -> {
                Diocese d = dioceseRepo.findById(targetId)
                        .orElseThrow(() -> notFound("Diocese", targetId));
                if (data.containsKey("name")) d.setName((String) data.get("name"));
                if (data.containsKey("code")) d.setCode((String) data.get("code"));
                dioceseRepo.save(d);
            }
            case REGION -> {
                Region r = regionRepo.findById(targetId)
                        .orElseThrow(() -> notFound("Region", targetId));
                if (data.containsKey("name")) r.setName((String) data.get("name"));
                if (data.containsKey("code")) r.setCode((String) data.get("code"));
                regionRepo.save(r);
            }
        }
    }

    private void applyDelete(EntityProposal proposal) {
        UUID targetId = proposal.getTargetId();
        switch (proposal.getEntityType()) {
            case PARISH  -> parishRepo.deleteById(targetId);
            case DIOCESE -> dioceseRepo.deleteById(targetId);
            case REGION  -> regionRepo.deleteById(targetId);
        }
    }

    private void grantAdminRole(AppUser proposer, ProposalEntityType entityType, UUID entityId) {
        UserRole.UserRoleBuilder builder = UserRole.builder()
                .user(proposer)
                .role(Role.AMMINISTRATORE)
                .grantedAt(OffsetDateTime.now());
        switch (entityType) {
            case PARISH  -> builder.level(Level.PARROCCHIALE).parish(parishRepo.getReferenceById(entityId));
            case DIOCESE -> builder.level(Level.DIOCESANO).diocese(dioceseRepo.getReferenceById(entityId));
            case REGION  -> builder.level(Level.REGIONALE).region(regionRepo.getReferenceById(entityId));
        }
        roleRepo.save(builder.build());
    }

    // -------------------------------------------------------------------------
    // Helpers

    private EntityProposal load(UUID id) {
        return proposalRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Proposal not found"));
    }

    private EntityProposal loadPending(UUID id) {
        EntityProposal p = load(id);
        if (p.getStatus() != ProposalStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Proposal is already " + p.getStatus());
        }
        return p;
    }

    private AppUser loadUser(UUID userId) {
        return userRepo.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private void validateTargetConstraint(CreateProposalRequest req) {
        boolean createOp  = req.operation() == ProposalOperation.CREATE;
        boolean hasTarget  = req.targetId() != null;
        if (createOp && hasTarget) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "targetId must be null for CREATE proposals");
        }
        if (!createOp && !hasTarget) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "targetId is required for UPDATE/DELETE proposals");
        }
    }

    private Map<String, Object> parsePayload(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "Invalid proposal payload JSON: " + e.getMessage());
        }
    }

    private static String requireString(Map<String, Object> data, String key) {
        Object val = data.get(key);
        if (val == null || val.toString().isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "Missing required field in payload: " + key);
        }
        return val.toString();
    }

    private static ResponseStatusException notFound(String entity, UUID id) {
        return new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, entity + " not found: " + id);
    }

    private ProposalDto toDto(EntityProposal p) {
        return new ProposalDto(
                p.getId(),
                p.getProposedBy().getId(),
                p.getProposedBy().getEmail(),
                p.getEntityType(),
                p.getOperation(),
                p.getTargetId(),
                p.getPayload(),
                p.getStatus(),
                p.getReviewNote(),
                p.getReviewedBy() != null ? p.getReviewedBy().getId() : null,
                p.getReviewedAt(),
                p.getCreatedAt()
        );
    }
}
