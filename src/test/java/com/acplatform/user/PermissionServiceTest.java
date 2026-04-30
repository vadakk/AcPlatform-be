package com.acplatform.user;

import com.acplatform.common.ContentRef;
import com.acplatform.common.UserReach;
import com.acplatform.common.enums.Level;
import com.acplatform.common.enums.Visibility;
import com.acplatform.organization.Branch;
import com.acplatform.organization.Diocese;
import com.acplatform.organization.Parish;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PermissionServiceTest {

    @Mock UserRoleRepository userRoleRepository;
    @InjectMocks PermissionService service;

    private static final UUID USER    = UUID.randomUUID();
    private static final UUID CREATOR = UUID.randomUUID();
    private static final UUID COLLAB  = UUID.randomUUID();
    private static final UUID EDITOR  = UUID.randomUUID();
    private static final UUID PARISH  = UUID.randomUUID();

    // ---- helpers ----

    /** Reach that covers the default PARISH. */
    private static UserReach reachCovering(UUID parishId) {
        return new UserReach(false, Set.of(), Set.of(), Set.of(parishId), true, Set.of());
    }

    private static UserReach emptyReach() { return UserReach.empty(); }

    private static ContentRef published(Visibility vis) {
        return new ContentRef(CREATOR, true, vis,
                Level.PARROCCHIALE, PARISH, null, null,
                Set.of(COLLAB, EDITOR), Set.of(EDITOR));
    }

    private static ContentRef draft(Visibility vis) {
        return new ContentRef(CREATOR, false, vis,
                Level.PARROCCHIALE, PARISH, null, null,
                Set.of(COLLAB, EDITOR), Set.of(EDITOR));
    }

    private static Parish parish(UUID id) { Parish p = new Parish(); p.setId(id); return p; }
    private static Diocese diocese(UUID id) { Diocese d = new Diocese(); d.setId(id); return d; }
    private static Branch branch(UUID id)   { Branch b = new Branch();   b.setId(id); return b; }

    private static UserRole role(Role r, Level l, Parish p, Diocese d, Branch b) {
        return UserRole.builder().role(r).level(l)
                .parish(p).diocese(d).branch(b)
                .grantedAt(OffsetDateTime.now()).build();
    }

    // =========================================================================
    // canRead
    // =========================================================================

    @Test
    void canRead_published_inReach_true() {
        assertThat(service.canRead(reachCovering(PARISH), USER, published(Visibility.PUBBLICO))).isTrue();
    }

    @Test
    void canRead_published_outOfReach_false() {
        assertThat(service.canRead(emptyReach(), USER, published(Visibility.PUBBLICO))).isFalse();
    }

    @Test
    void canRead_draft_strangerUser_false() {
        assertThat(service.canRead(reachCovering(PARISH), USER, draft(Visibility.PUBBLICO))).isFalse();
    }

    @Test
    void canRead_draft_isCreator_true() {
        assertThat(service.canRead(emptyReach(), CREATOR, draft(Visibility.PUBBLICO))).isTrue();
    }

    @Test
    void canRead_draft_isCollaborator_true() {
        assertThat(service.canRead(emptyReach(), COLLAB, draft(Visibility.PUBBLICO))).isTrue();
    }

    @Test
    void canRead_published_isCreator_trueEvenOutOfReach() {
        assertThat(service.canRead(emptyReach(), CREATOR, published(Visibility.PUBBLICO))).isTrue();
    }

    // =========================================================================
    // canSeeDetails
    // =========================================================================

    @Test
    void canSeeDetails_pubblico_inReach_true() {
        assertThat(service.canSeeDetails(reachCovering(PARISH), USER, published(Visibility.PUBBLICO))).isTrue();
    }

    @Test
    void canSeeDetails_riservato_isCreator_true() {
        assertThat(service.canSeeDetails(emptyReach(), CREATOR, published(Visibility.RISERVATO))).isTrue();
    }

    @Test
    void canSeeDetails_riservato_isCollaborator_true() {
        assertThat(service.canSeeDetails(emptyReach(), COLLAB, published(Visibility.RISERVATO))).isTrue();
    }

    @Test
    void canSeeDetails_riservato_inReachButStranger_false() {
        assertThat(service.canSeeDetails(reachCovering(PARISH), USER, published(Visibility.RISERVATO))).isFalse();
    }

    @Test
    void canSeeDetails_pubblico_draft_stranger_false() {
        // Draft + PUBBLICO + no special relationship → canRead is false → canSeeDetails false too
        assertThat(service.canSeeDetails(reachCovering(PARISH), USER, draft(Visibility.PUBBLICO))).isFalse();
    }

    // =========================================================================
    // canEdit
    // =========================================================================

    @Test
    void canEdit_isCreator_true() {
        assertThat(service.canEdit(CREATOR, CREATOR, Set.of())).isTrue();
    }

    @Test
    void canEdit_isEditor_true() {
        assertThat(service.canEdit(EDITOR, CREATOR, Set.of(EDITOR))).isTrue();
    }

    @Test
    void canEdit_isViewer_false() {
        // COLLAB is in collaboratorIds but not in editorIds
        assertThat(service.canEdit(COLLAB, CREATOR, Set.of(EDITOR))).isFalse();
    }

    @Test
    void canEdit_unrelated_false() {
        assertThat(service.canEdit(USER, CREATOR, Set.of(EDITOR))).isFalse();
    }

    // =========================================================================
    // canCreate
    // =========================================================================

    @Test
    void canCreate_responsabile_parrocchiale_omnicomprensivo_true() {
        when(userRoleRepository.findActiveByUserId(USER))
                .thenReturn(List.of(role(Role.RESPONSABILE, Level.PARROCCHIALE, parish(PARISH), null, null)));

        assertThat(service.canCreate(USER, Level.PARROCCHIALE, PARISH, null, null, List.of(UUID.randomUUID()))).isTrue();
    }

    @Test
    void canCreate_responsabile_parrocchiale_matchingBranch_true() {
        UUID bId = UUID.randomUUID();
        when(userRoleRepository.findActiveByUserId(USER))
                .thenReturn(List.of(role(Role.RESPONSABILE, Level.PARROCCHIALE, parish(PARISH), null, branch(bId))));

        assertThat(service.canCreate(USER, Level.PARROCCHIALE, PARISH, null, null, List.of(bId))).isTrue();
    }

    @Test
    void canCreate_responsabile_parrocchiale_noMatchingBranch_false() {
        UUID bId = UUID.randomUUID();
        when(userRoleRepository.findActiveByUserId(USER))
                .thenReturn(List.of(role(Role.RESPONSABILE, Level.PARROCCHIALE, parish(PARISH), null, branch(bId))));

        assertThat(service.canCreate(USER, Level.PARROCCHIALE, PARISH, null, null, List.of(UUID.randomUUID()))).isFalse();
    }

    @Test
    void canCreate_amministratore_false() {
        when(userRoleRepository.findActiveByUserId(USER))
                .thenReturn(List.of(role(Role.AMMINISTRATORE, Level.PARROCCHIALE, parish(PARISH), null, null)));

        assertThat(service.canCreate(USER, Level.PARROCCHIALE, PARISH, null, null, List.of())).isFalse();
    }

    @Test
    void canCreate_membro_false() {
        when(userRoleRepository.findActiveByUserId(USER))
                .thenReturn(List.of(role(Role.MEMBRO, Level.PARROCCHIALE, parish(PARISH), null, null)));

        assertThat(service.canCreate(USER, Level.PARROCCHIALE, PARISH, null, null, List.of())).isFalse();
    }

    @Test
    void canCreate_responsabile_wrongLevel_false() {
        UUID dioceseId = UUID.randomUUID();
        when(userRoleRepository.findActiveByUserId(USER))
                .thenReturn(List.of(role(Role.RESPONSABILE, Level.DIOCESANO, null, diocese(dioceseId), null)));

        // User has DIOCESANO role but tries to create at PARROCCHIALE — different level
        assertThat(service.canCreate(USER, Level.PARROCCHIALE, PARISH, null, null, List.of())).isFalse();
    }

    @Test
    void canCreate_responsabile_wrongEntity_sameLevel_false() {
        UUID otherParish = UUID.randomUUID();
        when(userRoleRepository.findActiveByUserId(USER))
                .thenReturn(List.of(role(Role.RESPONSABILE, Level.PARROCCHIALE, parish(otherParish), null, null)));

        assertThat(service.canCreate(USER, Level.PARROCCHIALE, PARISH, null, null, List.of())).isFalse();
    }

    @Test
    void canCreate_noRoles_false() {
        when(userRoleRepository.findActiveByUserId(USER)).thenReturn(List.of());

        assertThat(service.canCreate(USER, Level.PARROCCHIALE, PARISH, null, null, List.of())).isFalse();
    }

    @Test
    void canCreate_educatore_diocesano_omnicomprensivo_true() {
        UUID dioceseId = UUID.randomUUID();
        when(userRoleRepository.findActiveByUserId(USER))
                .thenReturn(List.of(role(Role.EDUCATORE, Level.DIOCESANO, null, diocese(dioceseId), null)));

        assertThat(service.canCreate(USER, Level.DIOCESANO, null, dioceseId, null, List.of(UUID.randomUUID()))).isTrue();
    }

    @Test
    void canCreate_nazionale_omnicomprensivo_true() {
        when(userRoleRepository.findActiveByUserId(USER))
                .thenReturn(List.of(role(Role.RESPONSABILE, Level.NAZIONALE, null, null, null)));

        assertThat(service.canCreate(USER, Level.NAZIONALE, null, null, null, List.of(UUID.randomUUID()))).isTrue();
    }
}
