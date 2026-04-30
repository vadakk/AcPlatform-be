package com.acplatform.user;

import com.acplatform.common.UserReach;
import com.acplatform.common.enums.Level;
import com.acplatform.organization.Branch;
import com.acplatform.organization.Diocese;
import com.acplatform.organization.DioceseRepository;
import com.acplatform.organization.Parish;
import com.acplatform.organization.ParishRepository;
import com.acplatform.organization.Region;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserReachServiceTest {

    @Mock UserRoleRepository userRoleRepository;
    @Mock DioceseRepository  dioceseRepository;
    @Mock ParishRepository   parishRepository;

    @InjectMocks UserReachService service;

    private static final UUID USER_ID = UUID.randomUUID();

    // --- entity factories ---

    private static Diocese diocese(UUID id) {
        Diocese d = new Diocese(); d.setId(id); return d;
    }
    private static Parish parish(UUID id) {
        Parish p = new Parish(); p.setId(id); return p;
    }
    private static Region region(UUID id) {
        Region r = new Region(); r.setId(id); return r;
    }
    private static Branch branch(UUID id) {
        Branch b = new Branch(); b.setId(id); return b;
    }

    // --- role factories ---

    private static UserRole parochialRole(Parish p, Branch b) {
        return UserRole.builder().role(Role.RESPONSABILE).level(Level.PARROCCHIALE)
                .parish(p).branch(b).grantedAt(OffsetDateTime.now()).build();
    }
    private static UserRole diocesanRole(Diocese d, Branch b) {
        return UserRole.builder().role(Role.RESPONSABILE).level(Level.DIOCESANO)
                .diocese(d).branch(b).grantedAt(OffsetDateTime.now()).build();
    }
    private static UserRole regionalRole(Region r, Branch b) {
        return UserRole.builder().role(Role.RESPONSABILE).level(Level.REGIONALE)
                .region(r).branch(b).grantedAt(OffsetDateTime.now()).build();
    }
    private static UserRole nazionaleRole(Branch b) {
        return UserRole.builder().role(Role.RESPONSABILE).level(Level.NAZIONALE)
                .branch(b).grantedAt(OffsetDateTime.now()).build();
    }

    // --- tests ---

    @Test
    void noRoles_returnsEmptyReach() {
        when(userRoleRepository.findActiveByUserId(USER_ID)).thenReturn(List.of());

        UserReach reach = service.computeReach(USER_ID);

        assertThat(reach.national()).isFalse();
        assertThat(reach.hasAnyRole()).isFalse();
        verifyNoInteractions(dioceseRepository, parishRepository);
    }

    @Test
    void parochialRole_addsOnlyParish() {
        UUID pId = UUID.randomUUID();
        when(userRoleRepository.findActiveByUserId(USER_ID))
                .thenReturn(List.of(parochialRole(parish(pId), null)));

        UserReach reach = service.computeReach(USER_ID);

        assertThat(reach.parishIds()).containsExactly(pId);
        assertThat(reach.dioceseIds()).isEmpty();
        assertThat(reach.regionIds()).isEmpty();
        verifyNoInteractions(dioceseRepository, parishRepository);
    }

    @Test
    void diocesanRole_addsDioceseAndExpandsParishes() {
        UUID dId = UUID.randomUUID();
        UUID p1 = UUID.randomUUID(), p2 = UUID.randomUUID();
        when(userRoleRepository.findActiveByUserId(USER_ID))
                .thenReturn(List.of(diocesanRole(diocese(dId), null)));
        when(parishRepository.findByDioceseIdOrderByName(dId))
                .thenReturn(List.of(parish(p1), parish(p2)));

        UserReach reach = service.computeReach(USER_ID);

        assertThat(reach.dioceseIds()).containsExactly(dId);
        assertThat(reach.parishIds()).containsExactlyInAnyOrder(p1, p2);
        assertThat(reach.regionIds()).isEmpty();
        verifyNoInteractions(dioceseRepository);
    }

    @Test
    void regionalRole_expandsDiocesesAndParishes() {
        UUID rId = UUID.randomUUID();
        UUID d1 = UUID.randomUUID(), d2 = UUID.randomUUID();
        UUID p1 = UUID.randomUUID(), p2 = UUID.randomUUID(), p3 = UUID.randomUUID();
        when(userRoleRepository.findActiveByUserId(USER_ID))
                .thenReturn(List.of(regionalRole(region(rId), null)));
        when(dioceseRepository.findByRegionIdOrderByName(rId))
                .thenReturn(List.of(diocese(d1), diocese(d2)));
        when(parishRepository.findByDioceseIdOrderByName(d1))
                .thenReturn(List.of(parish(p1), parish(p2)));
        when(parishRepository.findByDioceseIdOrderByName(d2))
                .thenReturn(List.of(parish(p3)));

        UserReach reach = service.computeReach(USER_ID);

        assertThat(reach.regionIds()).containsExactly(rId);
        assertThat(reach.dioceseIds()).containsExactlyInAnyOrder(d1, d2);
        assertThat(reach.parishIds()).containsExactlyInAnyOrder(p1, p2, p3);
        assertThat(reach.national()).isFalse();
    }

    @Test
    void nazionaleRole_setsNationalAndSkipsExpansion() {
        when(userRoleRepository.findActiveByUserId(USER_ID))
                .thenReturn(List.of(nazionaleRole(null)));

        UserReach reach = service.computeReach(USER_ID);

        assertThat(reach.national()).isTrue();
        assertThat(reach.regionIds()).isEmpty();
        assertThat(reach.dioceseIds()).isEmpty();
        assertThat(reach.parishIds()).isEmpty();
        verifyNoInteractions(dioceseRepository, parishRepository);
    }

    @Test
    void multipleRoles_unionsReach() {
        UUID dId   = UUID.randomUUID();
        UUID p1    = UUID.randomUUID(), p2 = UUID.randomUUID();
        UUID pExtra = UUID.randomUUID();
        when(userRoleRepository.findActiveByUserId(USER_ID)).thenReturn(List.of(
                diocesanRole(diocese(dId), null),
                parochialRole(parish(pExtra), null)
        ));
        when(parishRepository.findByDioceseIdOrderByName(dId))
                .thenReturn(List.of(parish(p1), parish(p2)));

        UserReach reach = service.computeReach(USER_ID);

        assertThat(reach.dioceseIds()).containsExactly(dId);
        assertThat(reach.parishIds()).containsExactlyInAnyOrder(p1, p2, pExtra);
    }

    @Test
    void nullBranch_setsAllBranches() {
        when(userRoleRepository.findActiveByUserId(USER_ID))
                .thenReturn(List.of(parochialRole(parish(UUID.randomUUID()), null)));

        assertThat(service.computeReach(USER_ID).allBranches()).isTrue();
    }

    @Test
    void specificBranch_addsToCoveredBranchIds() {
        UUID bId = UUID.randomUUID();
        when(userRoleRepository.findActiveByUserId(USER_ID))
                .thenReturn(List.of(parochialRole(parish(UUID.randomUUID()), branch(bId))));

        UserReach reach = service.computeReach(USER_ID);

        assertThat(reach.allBranches()).isFalse();
        assertThat(reach.coveredBranchIds()).containsExactly(bId);
    }

    @Test
    void multipleBranches_unionOfCoveredIds() {
        UUID b1 = UUID.randomUUID(), b2 = UUID.randomUUID();
        when(userRoleRepository.findActiveByUserId(USER_ID)).thenReturn(List.of(
                parochialRole(parish(UUID.randomUUID()), branch(b1)),
                parochialRole(parish(UUID.randomUUID()), branch(b2))
        ));

        UserReach reach = service.computeReach(USER_ID);

        assertThat(reach.allBranches()).isFalse();
        assertThat(reach.coveredBranchIds()).containsExactlyInAnyOrder(b1, b2);
    }

    @Test
    void nazionaleRole_withSpecificBranch_capturesBranchCoverage() {
        UUID bId = UUID.randomUUID();
        when(userRoleRepository.findActiveByUserId(USER_ID))
                .thenReturn(List.of(nazionaleRole(branch(bId))));

        UserReach reach = service.computeReach(USER_ID);

        assertThat(reach.national()).isTrue();
        assertThat(reach.allBranches()).isFalse();
        assertThat(reach.coveredBranchIds()).containsExactly(bId);
        verifyNoInteractions(dioceseRepository, parishRepository);
    }
}
