package com.acplatform.common;

import com.acplatform.common.enums.Level;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class UserReachTest {

    // --- empty ---

    @Test
    void empty_hasNoRole() {
        assertThat(UserReach.empty().hasAnyRole()).isFalse();
    }

    @Test
    void empty_coversNothing() {
        UserReach r = UserReach.empty();
        UUID id = UUID.randomUUID();
        // Even NAZIONALE is false for a user with no roles
        assertThat(r.coversEntity(Level.NAZIONALE,    null, null, null)).isFalse();
        assertThat(r.coversEntity(Level.REGIONALE,    null, null,  id)).isFalse();
        assertThat(r.coversEntity(Level.DIOCESANO,    null,  id, null)).isFalse();
        assertThat(r.coversEntity(Level.PARROCCHIALE,  id, null, null)).isFalse();
    }

    // --- NAZIONALE reach ---

    @Test
    void national_coversAllLevels() {
        UserReach r = new UserReach(true, Set.of(), Set.of(), Set.of(), false, Set.of());
        UUID id = UUID.randomUUID();
        assertThat(r.coversEntity(Level.NAZIONALE,    null, null, null)).isTrue();
        assertThat(r.coversEntity(Level.REGIONALE,    null, null,  id)).isTrue();
        assertThat(r.coversEntity(Level.DIOCESANO,    null,  id, null)).isTrue();
        assertThat(r.coversEntity(Level.PARROCCHIALE,  id, null, null)).isTrue();
    }

    // --- sub-national reach ---

    @Test
    void parochialReach_coversOwnParish_andNazionale() {
        UUID own   = UUID.randomUUID();
        UUID other = UUID.randomUUID();
        UserReach r = new UserReach(false, Set.of(), Set.of(), Set.of(own), false, Set.of());

        assertThat(r.coversEntity(Level.PARROCCHIALE,  own, null, null)).isTrue();
        assertThat(r.coversEntity(Level.PARROCCHIALE, other, null, null)).isFalse();
        assertThat(r.coversEntity(Level.DIOCESANO, null, other, null)).isFalse();
        assertThat(r.coversEntity(Level.NAZIONALE, null, null, null)).isTrue(); // national visible to any role-holder
    }

    @Test
    void diocesanReach_coversDioceseAndNazionale_notOtherLevels() {
        UUID ownDio   = UUID.randomUUID();
        UUID otherDio = UUID.randomUUID();
        UserReach r = new UserReach(false, Set.of(), Set.of(ownDio), Set.of(), false, Set.of());

        assertThat(r.coversEntity(Level.DIOCESANO, null, ownDio,   null)).isTrue();
        assertThat(r.coversEntity(Level.DIOCESANO, null, otherDio, null)).isFalse();
        assertThat(r.coversEntity(Level.NAZIONALE, null, null,     null)).isTrue();
        assertThat(r.coversEntity(Level.REGIONALE, null, null, UUID.randomUUID())).isFalse();
    }

    // --- branch coverage ---

    @Test
    void coversBranch_allBranches_alwaysTrue() {
        UserReach r = new UserReach(false, Set.of(), Set.of(), Set.of(), true, Set.of());
        assertThat(r.coversBranch(UUID.randomUUID())).isTrue();
    }

    @Test
    void coversBranch_specific_onlyOwnBranch() {
        UUID own   = UUID.randomUUID();
        UUID other = UUID.randomUUID();
        UserReach r = new UserReach(false, Set.of(), Set.of(), Set.of(), false, Set.of(own));
        assertThat(r.coversBranch(own)).isTrue();
        assertThat(r.coversBranch(other)).isFalse();
    }

    // --- hasAnyRole ---

    @Test
    void hasAnyRole_withRegion_isTrue() {
        UserReach r = new UserReach(false, Set.of(UUID.randomUUID()), Set.of(), Set.of(), false, Set.of());
        assertThat(r.hasAnyRole()).isTrue();
    }
}
