package com.acplatform.organization.admin;

import com.acplatform.common.enums.Level;
import com.acplatform.organization.BranchRepository;
import com.acplatform.organization.DioceseRepository;
import com.acplatform.organization.ParishRepository;
import com.acplatform.organization.RegionRepository;
import com.acplatform.organization.admin.dto.AssignRoleRequest;
import com.acplatform.organization.admin.dto.UserRoleDto;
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
public class AdminService {

    private final UserRoleRepository roleRepo;
    private final AppUserRepository  userRepo;
    private final ParishRepository   parishRepo;
    private final DioceseRepository  dioceseRepo;
    private final RegionRepository   regionRepo;
    private final BranchRepository   branchRepo;

    public AdminService(UserRoleRepository roleRepo,
                        AppUserRepository userRepo,
                        ParishRepository parishRepo,
                        DioceseRepository dioceseRepo,
                        RegionRepository regionRepo,
                        BranchRepository branchRepo) {
        this.roleRepo    = roleRepo;
        this.userRepo    = userRepo;
        this.parishRepo  = parishRepo;
        this.dioceseRepo = dioceseRepo;
        this.regionRepo  = regionRepo;
        this.branchRepo  = branchRepo;
    }

    // -------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<UserRoleDto> listMembers(UUID callerId, Level level, UUID entityId) {
        requireAdmin(callerId, level, entityId);
        EntityIds ids = toEntityIds(level, entityId);
        return roleRepo.findActiveByEntity(level, ids.parishId(), ids.dioceseId(), ids.regionId())
                .stream().map(AdminService::toDto).toList();
    }

    public UserRoleDto assignRole(UUID callerId, AssignRoleRequest req) {
        requireAdmin(callerId, req.level(), req.entityId());

        AppUser target = userRepo.findById(req.userId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        EntityIds ids = toEntityIds(req.level(), req.entityId());

        boolean duplicate = roleRepo.existsActive(
                req.userId(), req.role(), req.level(),
                ids.parishId(), ids.dioceseId(), ids.regionId());
        if (duplicate) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "User already holds role " + req.role() + " at this entity");
        }

        UserRole.UserRoleBuilder builder = UserRole.builder()
                .user(target)
                .role(req.role())
                .level(req.level())
                .grantedAt(OffsetDateTime.now());
        applyEntityFk(builder, req.level(), req.entityId());
        if (req.branchId() != null) {
            builder.branch(branchRepo.getReferenceById(req.branchId()));
        }

        return toDto(roleRepo.save(builder.build()));
    }

    public void revokeRole(UUID callerId, UUID roleId) {
        UserRole role = roleRepo.findById(roleId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Role not found"));
        if (role.getRevokedAt() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Role is already revoked");
        }
        requireAdmin(callerId, role.getLevel(), entityIdOf(role));
        role.setRevokedAt(OffsetDateTime.now());
        roleRepo.save(role);
    }

    public void removeMember(UUID callerId, Level level, UUID entityId, UUID targetUserId) {
        requireAdmin(callerId, level, entityId);
        EntityIds ids = toEntityIds(level, entityId);
        List<UserRole> roles = roleRepo.findActiveByUserAndEntity(
                targetUserId, level, ids.parishId(), ids.dioceseId(), ids.regionId());
        if (roles.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "User has no active roles at this entity");
        }
        OffsetDateTime now = OffsetDateTime.now();
        roles.forEach(r -> r.setRevokedAt(now));
        roleRepo.saveAll(roles);
    }

    // -------------------------------------------------------------------------
    // Private helpers

    private void requireAdmin(UUID callerId, Level level, UUID entityId) {
        EntityIds ids = toEntityIds(level, entityId);
        boolean isAdmin = roleRepo.existsActive(
                callerId, Role.AMMINISTRATORE, level,
                ids.parishId(), ids.dioceseId(), ids.regionId());
        if (!isAdmin) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "AMMINISTRATORE role required at this entity");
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

    private static UUID entityIdOf(UserRole role) {
        if (role.getParish()  != null) return role.getParish().getId();
        if (role.getDiocese() != null) return role.getDiocese().getId();
        if (role.getRegion()  != null) return role.getRegion().getId();
        return null; // NAZIONALE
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
