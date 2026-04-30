package com.acplatform.initiative;

import com.acplatform.common.enums.Level;
import com.acplatform.common.enums.Visibility;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Repository
public interface InitiativeRepository extends JpaRepository<Initiative, UUID> {

    List<Initiative> findByPastoralYearIdAndDeletedAtIsNull(UUID pastoralYearId);

    List<Initiative> findByLevelAndParishIdAndDeletedAtIsNull(Level level, UUID parishId);

    List<Initiative> findByLevelAndDioceseIdAndDeletedAtIsNull(Level level, UUID dioceseId);

    List<Initiative> findByLevelAndRegionIdAndDeletedAtIsNull(Level level, UUID regionId);

    /**
     * Calendar query: initiatives whose date range overlaps the requested
     * window. Visibility is filtered at service level against the user's
     * reach.
     */
    @Query("""
        select i from Initiative i
         where i.startDate <= :to
           and i.endDate   >= :from
           and i.deletedAt is null
        """)
    List<Initiative> findOverlapping(@Param("from") LocalDate from,
                                     @Param("to") LocalDate to);

    /** Calendar query: only published initiatives overlapping the window. */
    @Query("""
        select i from Initiative i
         where i.startDate    <= :to
           and i.endDate      >= :from
           and i.deletedAt    is null
           and i.publishedAt  is not null
        """)
    List<Initiative> findPublishedOverlapping(@Param("from") LocalDate from,
                                              @Param("to") LocalDate to);

    List<Initiative> findByVisibilityAndDeletedAtIsNull(Visibility visibility);
}
