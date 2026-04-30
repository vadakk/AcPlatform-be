package com.acplatform.user;

import com.acplatform.common.UserReach;
import com.acplatform.organization.Diocese;
import com.acplatform.organization.DioceseRepository;
import com.acplatform.organization.Parish;
import com.acplatform.organization.ParishRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Computes a user's organizational reach from their active role assignments.
 *
 * Expansion strategy:
 *  - NAZIONALE → national=true; no set expansion (short-circuit in coversEntity).
 *  - REGIONALE on R → expand R's dioceses, then each diocese's parishes.
 *  - DIOCESANO on D → expand D's parishes.
 *  - PARROCCHIALE on P → add P directly.
 *
 * Multiple roles are unioned. Duplicate expansion (e.g. two DIOCESANO roles
 * whose dioceses share parishes) is safe because the sets deduplicate naturally.
 */
@Service
public class UserReachService {

    private final UserRoleRepository userRoleRepository;
    private final DioceseRepository  dioceseRepository;
    private final ParishRepository   parishRepository;

    public UserReachService(UserRoleRepository userRoleRepository,
                            DioceseRepository dioceseRepository,
                            ParishRepository parishRepository) {
        this.userRoleRepository = userRoleRepository;
        this.dioceseRepository  = dioceseRepository;
        this.parishRepository   = parishRepository;
    }

    @Transactional(readOnly = true)
    public UserReach computeReach(UUID userId) {
        List<UserRole> roles = userRoleRepository.findActiveByUserId(userId);
        if (roles.isEmpty()) {
            return UserReach.empty();
        }

        boolean   national        = false;
        Set<UUID> regionIds       = new HashSet<>();
        Set<UUID> dioceseIds      = new HashSet<>();
        Set<UUID> parishIds       = new HashSet<>();
        boolean   allBranches     = false;
        Set<UUID> coveredBranchIds = new HashSet<>();

        for (UserRole role : roles) {
            if (role.getBranch() == null) {
                allBranches = true;
            } else {
                coveredBranchIds.add(role.getBranch().getId());
            }

            if (national) continue; // already covers everything; skip expansion

            switch (role.getLevel()) {
                case NAZIONALE -> national = true;

                case REGIONALE -> {
                    UUID regionId = role.getRegion().getId();
                    regionIds.add(regionId);
                    List<UUID> dIds = dioceseRepository.findByRegionIdOrderByName(regionId)
                            .stream().map(Diocese::getId).toList();
                    dioceseIds.addAll(dIds);
                    for (UUID dId : dIds) {
                        parishRepository.findByDioceseIdOrderByName(dId)
                                .stream().map(Parish::getId).forEach(parishIds::add);
                    }
                }

                case DIOCESANO -> {
                    UUID dioceseId = role.getDiocese().getId();
                    dioceseIds.add(dioceseId);
                    parishRepository.findByDioceseIdOrderByName(dioceseId)
                            .stream().map(Parish::getId).forEach(parishIds::add);
                }

                case PARROCCHIALE -> parishIds.add(role.getParish().getId());
            }
        }

        // When national=true the sub-sets are irrelevant (coversEntity short-circuits).
        if (national) {
            return new UserReach(true, Set.of(), Set.of(), Set.of(),
                                 allBranches, Set.copyOf(coveredBranchIds));
        }
        return new UserReach(false,
                             Set.copyOf(regionIds),
                             Set.copyOf(dioceseIds),
                             Set.copyOf(parishIds),
                             allBranches,
                             Set.copyOf(coveredBranchIds));
    }
}
