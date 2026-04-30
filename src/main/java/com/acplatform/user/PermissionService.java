package com.acplatform.user;

import com.acplatform.common.ContentRef;
import com.acplatform.common.UserReach;
import com.acplatform.common.enums.Level;
import com.acplatform.common.enums.Visibility;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Authorization logic for Meeting and Initiative records.
 *
 * Two-axis model (architecture §2.1–2.2):
 *  - Scope axis: level + entity + published_at determines who sees the record.
 *  - Content axis: visibility (PUBBLICO / RISERVATO) determines who sees the details.
 *
 * canRead / canSeeDetails / canEdit are pure functions — callers pre-compute
 * UserReach once and reuse it across multiple records in the same request.
 * canCreate hits the DB to verify the user has an authoring role at the exact
 * target level/entity with matching branch coverage.
 */
@Service
public class PermissionService {

    private final UserRoleRepository userRoleRepository;

    public PermissionService(UserRoleRepository userRoleRepository) {
        this.userRoleRepository = userRoleRepository;
    }

    // -------------------------------------------------------------------------
    // Read access
    // -------------------------------------------------------------------------

    /**
     * Can the user see this record on the calendar (title, date, location)?
     *
     * Drafts (published=false) are private to creator and collaborators.
     * Published records are visible to anyone whose reach covers the entity,
     * plus the creator and collaborators regardless of reach.
     */
    public boolean canRead(UserReach reach, UUID userId, ContentRef ref) {
        if (isCreatorOrCollaborator(userId, ref)) return true;
        if (!ref.published()) return false;
        return reach.coversEntity(ref.level(), ref.parishId(), ref.dioceseId(), ref.regionId());
    }

    /**
     * Can the user see the full content (objective, activity body, gospel)?
     *
     * PUBBLICO: same as {@link #canRead}.
     * RISERVATO: only creator and explicit collaborators, regardless of reach.
     */
    public boolean canSeeDetails(UserReach reach, UUID userId, ContentRef ref) {
        if (ref.visibility() == Visibility.PUBBLICO) {
            return canRead(reach, userId, ref);
        }
        // RISERVATO — details hidden from all but the inner circle
        return isCreatorOrCollaborator(userId, ref);
    }

    // -------------------------------------------------------------------------
    // Write access
    // -------------------------------------------------------------------------

    /**
     * Can the user modify an existing record?
     * Creator always can; collaborators only if their access_role = EDITOR.
     */
    public boolean canEdit(UUID userId, UUID creatorId, Set<UUID> editorIds) {
        return userId.equals(creatorId) || editorIds.contains(userId);
    }

    /**
     * Can the user create a new record at the given level, entity, and branches?
     *
     * Requirements (architecture §2.2):
     *  1. The user must have an authoring role (RESPONSABILE / EDUCATORE / ANIMATORE)
     *     at exactly the requested level — not AMMINISTRATORE, MEMBRO, or SIMPATIZZANTE.
     *  2. The role must target the exact entity (parish/diocese/region matching the FK).
     *  3. Branch coverage: at least one qualifying role must have branch_id IS NULL
     *     (omnicomprensivo) or have a branch_id that appears in {@code branchIds}.
     *
     * @param branchIds branches the new record will target; empty means no branch,
     *                  which only an omnicomprensivo role can satisfy.
     */
    @Transactional(readOnly = true)
    public boolean canCreate(UUID userId, Level level,
                             UUID parishId, UUID dioceseId, UUID regionId,
                             List<UUID> branchIds) {
        return userRoleRepository.findActiveByUserId(userId).stream()
                .filter(r -> r.getLevel() == level)
                .filter(r -> isAuthoringRole(r.getRole()))
                .filter(r -> entityMatches(r, parishId, dioceseId, regionId))
                .anyMatch(r -> coversAnyBranch(r, branchIds));
    }

    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    private static boolean isCreatorOrCollaborator(UUID userId, ContentRef ref) {
        return userId.equals(ref.creatorId()) || ref.collaboratorIds().contains(userId);
    }

    private static boolean isAuthoringRole(Role role) {
        return role == Role.RESPONSABILE || role == Role.EDUCATORE || role == Role.ANIMATORE;
    }

    private static boolean entityMatches(UserRole r, UUID parishId, UUID dioceseId, UUID regionId) {
        return switch (r.getLevel()) {
            case PARROCCHIALE -> r.getParish() != null && r.getParish().getId().equals(parishId);
            case DIOCESANO    -> r.getDiocese() != null && r.getDiocese().getId().equals(dioceseId);
            case REGIONALE    -> r.getRegion() != null && r.getRegion().getId().equals(regionId);
            case NAZIONALE    -> true;
        };
    }

    private static boolean coversAnyBranch(UserRole role, List<UUID> requestedBranchIds) {
        if (role.getBranch() == null) return true; // omnicomprensivo
        return requestedBranchIds.contains(role.getBranch().getId());
    }
}
