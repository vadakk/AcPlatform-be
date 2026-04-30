package com.acplatform.common;

import com.acplatform.common.enums.Level;

import java.util.Set;
import java.util.UUID;

/**
 * Immutable snapshot of everything an authenticated user can reach
 * in the organizational hierarchy, derived from their active roles.
 *
 * Rules (from architecture §2.1):
 *  - NAZIONALE role → national=true, short-circuits all entity checks.
 *  - REGIONALE role on R → regionIds contains R; dioceseIds/parishIds include
 *    all dioceses/parishes under R (expanded at construction time).
 *  - DIOCESANO role on D → dioceseIds contains D; parishIds includes D's parishes.
 *  - PARROCCHIALE role on P → parishIds contains P.
 *  - NAZIONALE-level records are visible to any user with at least one active role.
 *
 * Branch coverage is orthogonal: allBranches=true when any role has branch_id IS NULL
 * (omnicomprensivo); otherwise coveredBranchIds is the union of non-null branch_ids.
 */
public record UserReach(
        boolean national,
        Set<UUID> regionIds,
        Set<UUID> dioceseIds,
        Set<UUID> parishIds,
        boolean allBranches,
        Set<UUID> coveredBranchIds
) {
    public static UserReach empty() {
        return new UserReach(false, Set.of(), Set.of(), Set.of(), false, Set.of());
    }

    /**
     * Whether a record at the given level/entity is within this reach.
     * For NAZIONALE-level records use {@link #hasAnyRole()} instead — this
     * method returns true for NAZIONALE even when national=false, because
     * national records are visible to all users with any role.
     */
    public boolean coversEntity(Level level, UUID parishId, UUID dioceseId, UUID regionId) {
        if (national) return true;
        return switch (level) {
            case NAZIONALE    -> hasAnyRole();
            case REGIONALE    -> regionIds.contains(regionId);
            case DIOCESANO    -> dioceseIds.contains(dioceseId);
            case PARROCCHIALE -> parishIds.contains(parishId);
        };
    }

    /** Whether this reach covers a specific branch (used in authoring permission checks). */
    public boolean coversBranch(UUID branchId) {
        return allBranches || coveredBranchIds.contains(branchId);
    }

    public boolean hasAnyRole() {
        return national || !regionIds.isEmpty() || !dioceseIds.isEmpty() || !parishIds.isEmpty();
    }
}
