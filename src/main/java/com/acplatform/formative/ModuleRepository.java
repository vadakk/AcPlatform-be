package com.acplatform.formative;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ModuleRepository extends JpaRepository<Module, UUID> {

    /**
     * All non-deleted modules for a given group within a pastoral year,
     * ordered by their explicit `orderIndex`.
     */
    @Query("""
        select m from Module m
         where m.pastoralYear.id = :yearId
           and m.acGroup.id = :groupId
           and m.deletedAt is null
         order by m.orderIndex
        """)
    List<Module> findActiveByYearAndGroup(@Param("yearId") UUID pastoralYearId,
                                          @Param("groupId") UUID acGroupId);

    List<Module> findByAcGroupIdAndDeletedAtIsNull(UUID acGroupId);
}
