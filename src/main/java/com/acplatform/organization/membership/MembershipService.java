package com.acplatform.organization.membership;

import com.acplatform.common.enums.Level;
import com.acplatform.organization.DioceseRepository;
import com.acplatform.organization.ParishRepository;
import com.acplatform.organization.RegionRepository;
import com.acplatform.organization.admin.dto.UserRoleDto;
import com.acplatform.organization.membership.dto.JoinEntityRequest;
import com.acplatform.user.AppUser;
import com.acplatform.user.AppUserRepository;
import com.acplatform.user.Role;
import com.acplatform.user.UserRole;
import com.acplatform.user.UserRoleRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class MembershipService {

    private final UserRoleRepository roleRepo;
    private final AppUserRepository  userRepo;
    private final ParishRepository   parishRepo;
    private final DioceseRepository  dioceseRepo;
    private final RegionRepository   regionRepo;

    public MembershipService(UserRoleRepository roleRepo,
                              AppUserRepository userRepo,
                              ParishRepository parishRepo,
                              DioceseRepository dioceseRepo,
                              RegionRepository regionRepo) {
        this.roleRepo   = roleRepo;
        this.userRepo   = userRepo;
        this.parishRepo = parishRepo;
        this.dioceseRepo = dioceseRepo;
        this.regionRepo  = regionRepo;
    }

    public UserRoleDto join(UUID userId, JoinEntityRequest req) {
        AppUser user = userRepo.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        EntityIds ids = toEntityIds(req.level(), req.entityId());
        validateEntityExists(req.level(), req.entityId());

        // Prevent duplicate active membership
        List<UserRole> existing = roleRepo.findActiveByUserAndEntity(
                userId, req.level(), ids.parishId(), ids.dioceseId(), ids.regionId());
        if (!existing.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "User already has an active role at this entity");
        }

        // First joiner → AMMINISTRATORE; otherwise MEMBRO
        List<UserRole> entityRoles = roleRepo.findActiveByEntity(
                req.level(), ids.parishId(), ids.dioceseId(), ids.regionId());
        Role role = entityRoles.isEmpty() ? Role.AMMINISTRATORE : Role.MEMBRO;

        UserRole.UserRoleBuilder builder = UserRole.builder()
                .user(user)
                .role(role)
                .level(req.level())
                .grantedAt(OffsetDateTime.now());
        applyEntityFk(builder, req.level(), req.entityId());

        UserRole saved = roleRepo.save(builder.build());
        return toDto(saved);
    }

    // -------------------------------------------------------------------------

    private void validateEntityExists(Level level, UUID entityId) {
        boolean exists = switch (level) {
            case PARROCCHIALE -> entityId != null && parishRepo.existsById(entityId);
            case DIOCESANO    -> entityId != null && dioceseRepo.existsById(entityId);
            case REGIONALE    -> entityId != null && regionRepo.existsById(entityId);
            case NAZIONALE    -> true; // singleton, no entity row
        };
        if (!exists) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    level + " entity not found: " + entityId);
        }
    }

    private void applyEntityFk(UserRole.UserRoleBuilder builder, Level level, UUID entityId) {
        switch (level) {
            case PARROCCHIALE -> builder.parish(parishRepo.getReferenceById(entityId));
            case DIOCESANO    -> builder.diocese(dioceseRepo.getReferenceById(entityId));
            case REGIONALE    -> builder.region(regionRepo.getReferenceById(entityId));
            case NAZIONALE    -> {} // all FKs remain null
        }
    }

    static EntityIds toEntityIds(Level level, UUID entityId) {
        return switch (level) {
            case PARROCCHIALE -> new EntityIds(entityId, null, null);
            case DIOCESANO    -> new EntityIds(null, entityId, null);
            case REGIONALE    -> new EntityIds(null, null, entityId);
            case NAZIONALE    -> new EntityIds(null, null, null);
        };
    }

    static UserRoleDto toDto(UserRole ur) {
        AppUser u = ur.getUser();
        return new UserRoleDto(
                ur.getId(),
                u.getId(),
                u.getEmail(),
                u.getFirstName(),
                u.getLastName(),
                ur.getRole(),
                ur.getLevel(),
                ur.getParish()  != null ? ur.getParish().getId()  : null,
                ur.getDiocese() != null ? ur.getDiocese().getId() : null,
                ur.getRegion()  != null ? ur.getRegion().getId()  : null,
                ur.getBranch()  != null ? ur.getBranch().getId()  : null,
                ur.getGrantedAt()
        );
    }

    record EntityIds(UUID parishId, UUID dioceseId, UUID regionId) {}
}
